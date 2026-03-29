package com.aiagents.poc.model;

import jakarta.validation.constraints.NotBlank;

/**
 * HTTP request payload for all agent endpoints.
 */
public class AgentRequest {

    @NotBlank(message = "Task must not be blank")
    private String task;

    private String sessionId;
    private String context;

    public String getTask()                    { return task; }
    public void   setTask(String task)         { this.task = task; }

    public String getSessionId()               { return sessionId; }
    public void   setSessionId(String s)       { this.sessionId = s; }

    public String getContext()                 { return context; }
    public void   setContext(String context)   { this.context = context; }
}
