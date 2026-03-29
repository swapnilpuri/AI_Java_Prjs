import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatExpansionModule } from '@angular/material/expansion';
import { MatIconModule } from '@angular/material/icon';
import { MatDividerModule } from '@angular/material/divider';
import { ExecutionStep } from '../../models/agent.models';

@Component({
  selector: 'app-execution-trace',
  standalone: true,
  imports: [CommonModule, MatExpansionModule, MatIconModule, MatDividerModule],
  templateUrl: './execution-trace.component.html',
  styleUrl: './execution-trace.component.scss'
})
export class ExecutionTraceComponent {
  @Input() steps: ExecutionStep[] = [];
  @Input() llmCallCount = 0;
  @Input() totalTokens  = 0;

  formatInput(input: Record<string, unknown> | undefined): string {
    if (!input) return '';
    return JSON.stringify(input, null, 2);
  }

  stepIcon(type: string): string {
    const map: Record<string, string> = {
      THINK:   'psychology',
      ACT:     'build',
      OBSERVE: 'visibility',
      PLAN:    'account_tree',
      REFLECT: 'rate_review',
      ROUTE:   'alt_route'
    };
    return map[type] ?? 'circle';
  }
}
