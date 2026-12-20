package com.jobhunt.agent;

// A problem the user can understand and act on. The message is shown on the page.
public class AgentException extends RuntimeException {
    public AgentException(String message) { super(message); }
}
