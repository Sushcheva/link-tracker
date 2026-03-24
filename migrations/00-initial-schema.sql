-- Create chats table
CREATE TABLE IF NOT EXISTS chats (
    chat_id BIGINT PRIMARY KEY,
    registered_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Create links table
CREATE TABLE IF NOT EXISTS links (
    id BIGSERIAL PRIMARY KEY,
    url TEXT NOT NULL UNIQUE,
    last_check_time TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Create join table for many-to-many relationship
CREATE TABLE IF NOT EXISTS subscriptions (
    chat_id BIGINT REFERENCES chats(chat_id) ON DELETE CASCADE,
    link_id BIGINT REFERENCES links(id) ON DELETE CASCADE,
    PRIMARY KEY (chat_id, link_id)
);

-- Create tags table (for bonus task)
CREATE TABLE IF NOT EXISTS link_tags (
    id BIGSERIAL PRIMARY KEY,
    subscription_chat_id BIGINT,
    subscription_link_id BIGINT,
    tag_name TEXT NOT NULL,
    FOREIGN KEY (subscription_chat_id, subscription_link_id)
        REFERENCES subscriptions(chat_id, link_id) ON DELETE CASCADE
);

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_links_url ON links(url);
CREATE INDEX IF NOT EXISTS idx_subscriptions_chat_id ON subscriptions(chat_id);
ALTER TABLE link_tags ADD CONSTRAINT unique_chat_link_tag UNIQUE (subscription_chat_id, subscription_link_id, tag_name);
