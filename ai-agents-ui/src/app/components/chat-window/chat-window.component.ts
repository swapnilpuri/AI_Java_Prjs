import {
  Component, Input, Output, EventEmitter,
  ViewChild, ElementRef, AfterViewChecked
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatChipsModule } from '@angular/material/chips';
import { ExecutionTraceComponent } from '../execution-trace/execution-trace.component';
import { ChatEntry, AgentType } from '../../models/agent.models';

@Component({
  selector: 'app-chat-window',
  standalone: true,
  imports: [
    CommonModule, FormsModule,
    MatFormFieldModule, MatInputModule, MatButtonModule,
    MatIconModule, MatTooltipModule, MatProgressSpinnerModule,
    MatChipsModule, ExecutionTraceComponent
  ],
  templateUrl: './chat-window.component.html',
  styleUrl: './chat-window.component.scss'
})
export class ChatWindowComponent implements AfterViewChecked {

  @Input()  messages: ChatEntry[]   = [];
  @Input()  loading   = false;
  @Input()  agentType: AgentType    = 'react';

  @Output() sendTask = new EventEmitter<string>();

  @ViewChild('scrollContainer') private scrollRef!: ElementRef<HTMLDivElement>;
  @ViewChild('taskInput')       private inputRef!: ElementRef<HTMLTextAreaElement>;

  taskText = '';
  private lastScrollHeight = 0;

  ngAfterViewChecked(): void {
    const el = this.scrollRef?.nativeElement;
    if (el && el.scrollHeight !== this.lastScrollHeight) {
      el.scrollTop = el.scrollHeight;
      this.lastScrollHeight = el.scrollHeight;
    }
  }

  onSend(): void {
    const text = this.taskText.trim();
    if (!text || this.loading) return;
    this.sendTask.emit(text);
    this.taskText = '';
  }

  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.onSend();
    }
  }

  copyToClipboard(text: string): void {
    navigator.clipboard.writeText(text);
  }

  agentLabel(type: AgentType): string {
    return { react: 'ReAct Agent', plan: 'Planner Agent', orchestrate: 'Orchestrator' }[type];
  }

  agentIcon(type: AgentType): string {
    return { react: 'psychology', plan: 'account_tree', orchestrate: 'hub' }[type];
  }

  examplePrompts(): string[] {
    if (this.agentType === 'react') return [
      'What is 18% tip on a $95 dinner?',
      'What is the weather in London and Paris?',
      'Review this code: String pwd = "secret123";'
    ];
    if (this.agentType === 'plan') return [
      'Research agentic AI patterns and write a comparison report',
      'Explain microservices vs monolith with pros and cons',
      'Plan a learning path for Spring Boot and AI agents'
    ];
    return [
      'What is 20% of 340 and the weather in Tokyo?',
      'Compare Java 21 virtual threads with reactive programming',
      'Find information about OpenAI function calling'
    ];
  }
}
