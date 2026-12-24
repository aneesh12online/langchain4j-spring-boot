CREATE TABLE IF NOT EXISTS agentic_scope (
    agent_id  VARCHAR(300) NOT NULL,
    memory_id VARCHAR(100) NOT NULL,
    state     TEXT         NOT NULL,
    PRIMARY KEY (agent_id, memory_id)
);
