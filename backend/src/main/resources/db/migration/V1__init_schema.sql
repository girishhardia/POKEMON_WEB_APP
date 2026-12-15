CREATE TABLE saved_teams (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    format VARCHAR(16) NOT NULL,
    slots_json TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE battle_history (
    id VARCHAR(36) PRIMARY KEY,
    battle_id VARCHAR(32) NOT NULL UNIQUE,
    mode VARCHAR(16) NOT NULL,
    format VARCHAR(16) NOT NULL,
    winner_side VARCHAR(16),
    reason VARCHAR(255),
    turns_played INT NOT NULL,
    p1_team_json TEXT NOT NULL,
    p2_team_json TEXT NOT NULL,
    events_json TEXT,
    completed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_battle_history_completed_at ON battle_history (completed_at DESC);
