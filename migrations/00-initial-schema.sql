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

-- Create join table
CREATE TABLE IF NOT EXISTS subscriptions (
    chat_id BIGINT NOT NULL REFERENCES chats(chat_id) ON DELETE CASCADE,
    link_id BIGINT NOT NULL REFERENCES links(id) ON DELETE CASCADE,
    PRIMARY KEY (chat_id, link_id)
);

-- Create tags table
CREATE TABLE IF NOT EXISTS link_tags (
    id BIGSERIAL PRIMARY KEY,
    subscription_chat_id BIGINT NOT NULL,
    subscription_link_id BIGINT NOT NULL,
    tag_name TEXT NOT NULL,
    FOREIGN KEY (subscription_chat_id, subscription_link_id)
        REFERENCES subscriptions(chat_id, link_id) ON DELETE CASCADE,
    CONSTRAINT unique_chat_link_tag UNIQUE (subscription_chat_id, subscription_link_id, tag_name)
);
