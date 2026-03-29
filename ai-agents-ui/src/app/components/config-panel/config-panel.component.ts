import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatRadioModule } from '@angular/material/radio';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatDividerModule } from '@angular/material/divider';
import { AgentType } from '../../models/agent.models';

@Component({
  selector: 'app-config-panel',
  standalone: true,
  imports: [
    CommonModule, FormsModule,
    MatRadioModule, MatFormFieldModule, MatInputModule,
    MatButtonModule, MatIconModule, MatTooltipModule, MatDividerModule
  ],
  templateUrl: './config-panel.component.html',
  styleUrl: './config-panel.component.scss'
})
export class ConfigPanelComponent {

  @Input()  agentType: AgentType = 'react';
  @Input()  sessionId = '';
  @Input()  context   = '';

  @Output() agentTypeChange = new EventEmitter<AgentType>();
  @Output() sessionIdChange = new EventEmitter<string>();
  @Output() contextChange   = new EventEmitter<string>();
  @Output() clearSession    = new EventEmitter<void>();
  @Output() newSession      = new EventEmitter<void>();

  readonly agents: { value: AgentType; label: string; icon: string; desc: string }[] = [
    {
      value: 'react',
      label: 'ReAct Agent',
      icon: 'psychology',
      desc: 'Best for: tool lookups, calculations, single questions'
    },
    {
      value: 'plan',
      label: 'Planner Agent',
      icon: 'account_tree',
      desc: 'Best for: multi-step research, reports, complex tasks'
    },
    {
      value: 'orchestrate',
      label: 'Orchestrator',
      icon: 'hub',
      desc: 'Auto-routes to the best specialist agent'
    }
  ];
}
