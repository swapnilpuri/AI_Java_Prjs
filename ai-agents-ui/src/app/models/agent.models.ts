// ── Request ───────────────────────────────────────────────────────────────────

export interface AgentRequest {
  task: string;
  sessionId?: string;
  context?: string;
}

export type AgentType = 'react' | 'plan' | 'orchestrate';

// ── Response ──────────────────────────────────────────────────────────────────

export interface AgentResponse {
  agentType: string;
  sessionId: string;
  task: string;
  result: string | null;
  success: boolean;
  error?: string | null;
  executionTrace: ExecutionStep[] | null;
  totalTokensUsed: number;
  llmCallCount: number;
  completedAt: string;
}

export interface ExecutionStep {
  stepNumber: number;
  stepType: 'THINK' | 'ACT' | 'OBSERVE' | 'PLAN' | 'REFLECT' | 'ROUTE';
  description: string;
  toolName?: string;
  toolInput?: Record<string, unknown>;
  toolOutput?: string;
  tokensUsed?: number;
}

// ── Tool ──────────────────────────────────────────────────────────────────────

export interface ToolInfo {
  name: string;
  description: string;
  inputSchema: Record<string, unknown>;
}

// ── Health ────────────────────────────────────────────────────────────────────

export interface HealthInfo {
  status: string;
  agents: string[];
  tools: string[];
  activeSessions: number;
}

// ── Memory ────────────────────────────────────────────────────────────────────

export interface MemoryInfo {
  sessionId: string;
  messageCount: number;
  history: Array<{ role: string; content: string }>;
  workingMemory: Record<string, unknown>;
}

// ── UI Chat message (not the API model) ──────────────────────────────────────

export interface ChatEntry {
  id: string;
  role: 'user' | 'agent';
  text: string;
  timestamp: Date;
  agentType?: string;
  sessionId?: string;
  response?: AgentResponse;   // full response for agent entries
  loading?: boolean;
}
