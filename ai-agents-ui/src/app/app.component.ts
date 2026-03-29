import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatBadgeModule } from '@angular/material/badge';

import { AgentService } from './services/agent.service';
import { AgentType, ChatEntry, HealthInfo } from './models/agent.models';
import { ConfigPanelComponent } from './components/config-panel/config-panel.component';
import { ChatWindowComponent } from './components/chat-window/chat-window.component';
import { ToolsPanelComponent } from './components/tools-panel/tools-panel.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    MatToolbarModule, MatSidenavModule, MatIconModule,
    MatButtonModule, MatTooltipModule, MatSnackBarModule, MatBadgeModule,
    ConfigPanelComponent, ChatWindowComponent, ToolsPanelComponent
  ],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent implements OnInit {

  agentType: AgentType = 'react';
  sessionId = '';
  context   = '';
  messages: ChatEntry[] = [];
  loading   = false;
  health: HealthInfo | null = null;

  constructor(
    private agentService: AgentService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.generateSession();
    this.pollHealth();
  }

  // ── Config events ────────────────────────────────────────────────────────

  onAgentTypeChange(type: AgentType): void {
    this.agentType = type;
  }

  onNewSession(): void {
    this.generateSession();
    this.messages = [];
    this.snackBar.open('New session started', '', { duration: 2000 });
  }

  onClearSession(): void {
    if (!this.sessionId) return;
    this.agentService.clearMemory(this.sessionId).subscribe({
      next: () => {
        this.messages = [];
        this.snackBar.open('Session memory cleared', '', { duration: 2000 });
      },
      error: () => this.snackBar.open('Could not clear session', '', { duration: 2000 })
    });
  }

  // ── Send task ────────────────────────────────────────────────────────────

  onSendTask(text: string): void {
    if (this.loading) return;

    // Add user bubble immediately
    this.messages.push({
      id:        crypto.randomUUID(),
      role:      'user',
      text,
      timestamp: new Date()
    });

    this.loading = true;

    this.agentService.execute(this.agentType, {
      task:      text,
      sessionId: this.sessionId || undefined,
      context:   this.context   || undefined
    }).subscribe({
      next: response => {
        // Update sessionId from response (may have been auto-generated)
        if (response.sessionId) this.sessionId = response.sessionId;

        this.messages.push({
          id:        crypto.randomUUID(),
          role:      'agent',
          text:      response.result ?? response.error ?? '',
          timestamp: new Date(),
          agentType: response.agentType,
          sessionId: response.sessionId,
          response
        });
        this.loading = false;
      },
      error: err => {
        this.messages.push({
          id:        crypto.randomUUID(),
          role:      'agent',
          text:      err.error?.error ?? err.message ?? 'Unknown error',
          timestamp: new Date(),
          response:  {
            agentType: this.agentType, sessionId: this.sessionId,
            task: text, result: '', success: false,
            error: err.error?.error ?? err.message,
            executionTrace: [], totalTokensUsed: 0,
            llmCallCount: 0, completedAt: new Date().toISOString()
          }
        });
        this.loading = false;
      }
    });
  }

  // ── Health ────────────────────────────────────────────────────────────────

  private pollHealth(): void {
    this.agentService.getHealth().subscribe({
      next:  h => { this.health = h; setTimeout(() => this.pollHealth(), 30_000); },
      error: () => { this.health = null; setTimeout(() => this.pollHealth(), 10_000); }
    });
  }

  private generateSession(): void {
    this.sessionId = 'sess-' + Math.random().toString(36).slice(2, 10);
  }

  get isConnected(): boolean { return this.health?.status === 'UP'; }
}
