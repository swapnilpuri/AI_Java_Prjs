import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { AgentService } from '../../services/agent.service';
import { ToolInfo } from '../../models/agent.models';

const TOOL_ICONS: Record<string, string> = {
  calculator:  'calculate',
  web_search:  'search',
  get_weather: 'wb_sunny',
  code_review: 'code'
};

@Component({
  selector: 'app-tools-panel',
  standalone: true,
  imports: [CommonModule, MatExpansionModule, MatIconModule, MatTooltipModule, MatProgressSpinnerModule],
  templateUrl: './tools-panel.component.html',
  styleUrl: './tools-panel.component.scss'
})
export class ToolsPanelComponent implements OnInit {

  tools: ToolInfo[] = [];
  loading = true;

  constructor(private agentService: AgentService) {}

  ngOnInit(): void {
    this.agentService.getTools().subscribe({
      next:  tools => { this.tools = tools; this.loading = false; },
      error: ()    => { this.loading = false; }
    });
  }

  iconFor(name: string): string {
    return TOOL_ICONS[name] ?? 'extension';
  }
}
