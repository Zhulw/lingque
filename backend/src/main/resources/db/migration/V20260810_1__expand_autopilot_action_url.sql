-- Autopilot article hand-off URLs include URL-encoded Chinese prompts and can exceed 500 characters.
ALTER TABLE autopilot_task
    ALTER COLUMN action_url TYPE TEXT;
