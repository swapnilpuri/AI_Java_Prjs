import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AgentRequest, AgentResponse, AgentType,
  HealthInfo, MemoryInfo, ToolInfo
} from '../models/agent.models';

@Injectable({ providedIn: 'root' })
export class AgentService {

  private readonly base = '/api/agents';

  constructor(private http: HttpClient) {}

  // ── Agent calls ───────────────────────────────────────────────────────────

  execute(type: AgentType, request: AgentRequest): Observable<AgentResponse> {
    return this.http.post<AgentResponse>(`${this.base}/${type}`, request);
  }

  // ── Memory ────────────────────────────────────────────────────────────────

  getMemory(sessionId: string): Observable<MemoryInfo> {
    return this.http.get<MemoryInfo>(`${this.base}/memory/${sessionId}`);
  }

  clearMemory(sessionId: string): Observable<{ status: string }> {
    return this.http.delete<{ status: string }>(`${this.base}/memory/${sessionId}`);
  }

  // ── Tools & health ────────────────────────────────────────────────────────

  getTools(): Observable<ToolInfo[]> {
    return this.http.get<ToolInfo[]>(`${this.base}/tools`);
  }

  getHealth(): Observable<HealthInfo> {
    return this.http.get<HealthInfo>(`${this.base}/health`);
  }
}
