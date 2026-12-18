CREATE TABLE us_pulse_cities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    city_key VARCHAR(60) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    latitude DECIMAL(9,6) NOT NULL,
    longitude DECIMAL(9,6) NOT NULL,
    time_zone VARCHAR(80) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_us_pulse_cities_key (city_key)
);

INSERT INTO us_pulse_cities (city_key, display_name, latitude, longitude, time_zone) VALUES
('san-francisco', 'San Francisco / Silicon Valley', 37.774900, -122.419400, 'America/Los_Angeles'),
('seattle', 'Seattle', 47.606200, -122.332100, 'America/Los_Angeles'),
('los-angeles', 'Los Angeles', 34.052200, -118.243700, 'America/Los_Angeles'),
('austin', 'Austin', 30.267200, -97.743100, 'America/Chicago'),
('dallas', 'Dallas', 32.776700, -96.797000, 'America/Chicago'),
('houston', 'Houston', 29.760400, -95.369800, 'America/Chicago'),
('atlanta', 'Atlanta', 33.749000, -84.388000, 'America/New_York'),
('new-york', 'New York', 40.712800, -74.006000, 'America/New_York'),
('boston', 'Boston', 42.360100, -71.058900, 'America/New_York'),
('washington-dc', 'Washington, DC', 38.907200, -77.036900, 'America/New_York'),
('raleigh-durham', 'Raleigh-Durham', 35.779600, -78.638200, 'America/New_York'),
('chicago', 'Chicago', 41.878100, -87.629800, 'America/Chicago'),
('denver', 'Denver', 39.739200, -104.990300, 'America/Denver');

CREATE TABLE us_pulse_feed_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category VARCHAR(32) NOT NULL,
    headline VARCHAR(400) NOT NULL,
    summary TEXT NOT NULL,
    related_company VARCHAR(160) NULL,
    source_name VARCHAR(160) NOT NULL,
    source_url VARCHAR(1500) NOT NULL,
    external_key VARCHAR(600) NOT NULL,
    city_id BIGINT NULL,
    severity VARCHAR(32) NULL,
    issued_at DATETIME(6) NULL,
    expires_at DATETIME(6) NULL,
    published_at DATETIME(6) NULL,
    retrieved_at DATETIME(6) NOT NULL,
    details_json LONGTEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_us_pulse_feed_external_key (external_key),
    KEY idx_us_pulse_feed_category_time (category, published_at),
    KEY idx_us_pulse_feed_city_time (city_id, published_at),
    KEY idx_us_pulse_feed_active_expiry (active, expires_at),
    CONSTRAINT fk_us_pulse_feed_city FOREIGN KEY (city_id) REFERENCES us_pulse_cities (id)
);

CREATE TABLE us_pulse_bookmarks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    feed_item_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_us_pulse_bookmark_user_item (user_id, feed_item_id),
    KEY idx_us_pulse_bookmark_user_time (user_id, created_at),
    CONSTRAINT fk_us_pulse_bookmark_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_us_pulse_bookmark_item FOREIGN KEY (feed_item_id) REFERENCES us_pulse_feed_items (id)
);

CREATE TABLE us_pulse_quiz_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    category VARCHAR(40) NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    question_text VARCHAR(1200) NOT NULL,
    explanation VARCHAR(2000) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_us_pulse_quiz_category_active (category, active)
);

CREATE TABLE us_pulse_quiz_options (
    id BIGINT NOT NULL AUTO_INCREMENT,
    question_id BIGINT NOT NULL,
    option_text VARCHAR(600) NOT NULL,
    correct BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    KEY idx_us_pulse_quiz_option_question (question_id),
    CONSTRAINT fk_us_pulse_quiz_option_question FOREIGN KEY (question_id) REFERENCES us_pulse_quiz_questions (id) ON DELETE CASCADE
);

CREATE TABLE us_pulse_quiz_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    selected_option_ids VARCHAR(500) NOT NULL,
    correct BOOLEAN NOT NULL,
    attempted_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_us_pulse_quiz_attempt_user_time (user_id, attempted_at),
    CONSTRAINT fk_us_pulse_quiz_attempt_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_us_pulse_quiz_attempt_question FOREIGN KEY (question_id) REFERENCES us_pulse_quiz_questions (id)
);

INSERT INTO us_pulse_quiz_questions (id, category, difficulty, question_text, explanation, created_at) VALUES
(1, 'TIME_ZONES', 'BEGINNER', 'Which IANA time zone should be used for New York throughout the year?', 'America/New_York follows Eastern time and automatically accounts for daylight saving changes.', UTC_TIMESTAMP(6)),
(2, 'CORPORATE_CULTURE', 'BEGINNER', 'In a US client email, what does “COB” usually mean?', 'COB means close of business. Confirm the client’s local time zone when a deadline matters.', UTC_TIMESTAMP(6)),
(3, 'CORPORATE_CULTURE', 'BEGINNER', 'What is a professional response when a requested delivery date is at risk?', 'Raise the risk early, explain the impact, and propose a realistic next step or revised ETA.', UTC_TIMESTAMP(6)),
(4, 'TIME_ZONES', 'INTERMEDIATE', 'Why should teams use IANA time-zone names when scheduling across the US and India?', 'IANA zones apply daylight-saving rules and date rollovers for the selected locations.', UTC_TIMESTAMP(6)),
(5, 'TECHNOLOGY', 'BEGINNER', 'What should you check before sharing a technology news claim with a client?', 'Verify the original publisher, date, and source URL before treating a report as factual.', UTC_TIMESTAMP(6)),
(6, 'TIME_ZONES', 'INTERMEDIATE', 'Which details make a cross-time-zone meeting invitation clear? Select all that apply.', 'Include the calendar date, the meeting time zone, and the city or team context. A time alone can be ambiguous.', UTC_TIMESTAMP(6)),
(7, 'EMERGENCY_AWARENESS', 'BEGINNER', 'Where should you verify an urgent US weather warning?', 'Use the issuing authority’s official alert page. This awareness feed is not a substitute for official warning systems.', UTC_TIMESTAMP(6)),
(8, 'BUSINESS_HOLIDAYS', 'BEGINNER', 'What should you do before assuming a US client is available on a federal holiday?', 'Company policies and client calendars differ. Confirm the client’s working calendar before scheduling.', UTC_TIMESTAMP(6)),
(9, 'PROFESSIONAL_COMMUNICATION', 'BEGINNER', 'A delivery date may slip. What is the clearest first update to a client?', 'Give the current status, the impact, a realistic ETA, and the next update time. Raise risks early and do not promise an unverified date.', UTC_TIMESTAMP(6));

INSERT INTO us_pulse_quiz_options (question_id, option_text, correct) VALUES
(1, 'America/New_York', TRUE), (1, 'UTC-5', FALSE), (1, 'EST', FALSE), (1, 'Asia/Kolkata', FALSE),
(2, 'Calendar of business', FALSE), (2, 'Close of business', TRUE), (2, 'Central office building', FALSE), (2, 'Customer order brief', FALSE),
(3, 'Wait until the deadline passes', FALSE), (3, 'Raise the risk early and propose a next step', TRUE), (3, 'Change the date without telling anyone', FALSE), (3, 'Send only “blocked”', FALSE),
(4, 'They are shorter to type', FALSE), (4, 'They handle daylight saving and date changes', TRUE), (4, 'They never change UTC offset', FALSE), (4, 'They identify a city by postal code', FALSE),
(5, 'Check the original publisher, date, and link', TRUE), (5, 'Trust the headline alone', FALSE), (5, 'Use a screenshot without its source', FALSE), (5, 'Assume the first result is official', FALSE);

INSERT INTO us_pulse_quiz_options (question_id, option_text, correct) VALUES
(6, 'Calendar date', TRUE), (6, 'Time and time zone', TRUE), (6, 'City or team context', TRUE), (6, 'Only “tomorrow morning”', FALSE),
(7, 'The official issuing authority', TRUE), (7, 'An unverified social post', FALSE), (7, 'A screenshot with no source', FALSE), (7, 'This awareness feed as a guaranteed alert', FALSE),
(8, 'Confirm the client calendar and availability', TRUE), (8, 'Assume every employer closes identically', FALSE), (8, 'Schedule without checking local date', FALSE), (8, 'Treat the holiday as a personal preference', FALSE),
(9, 'Share the status, impact, realistic ETA, and next update time', TRUE), (9, 'Wait until the original due date has passed', FALSE), (9, 'Promise the earliest possible date without checking', FALSE), (9, 'Send only “delayed”', FALSE);

INSERT INTO us_pulse_feed_items (category, headline, summary, source_name, source_url, external_key, retrieved_at, active) VALUES
('CORPORATE_CULTURE', 'Use clear deadlines across time zones', 'When agreeing on a delivery date, include the date, time, and time zone. “By 5 PM” can mean different things to teams in India and the United States.', 'WTP Learning', 'https://www.timeanddate.com/worldclock/converter.html', 'learning:time-zone-deadlines:v1', UTC_TIMESTAMP(6), TRUE),
('CORPORATE_CULTURE', 'Make follow-ups easy to action', 'A concise follow-up names the open decision, the owner, and the requested response date. Keep the tone courteous and include enough context to avoid forcing the client to search earlier messages.', 'WTP Learning', 'https://www.plainlanguage.gov/guidelines/', 'learning:professional-follow-up:v1', UTC_TIMESTAMP(6), TRUE),
('TIME_ZONES', 'US–India scheduling: confirm the local date', 'US daylight-saving transitions do not happen on the same dates as India. Use city-based time zones and verify both local dates before sending an invitation.', 'WTP Learning', 'https://www.timeanddate.com/worldclock/converter.html', 'learning:dst-date-check:v1', UTC_TIMESTAMP(6), TRUE),
('CORPORATE_CULTURE', 'Business shorthand: EOD, EOW, ETA and PTO', 'EOD means end of day, EOW means end of week, ETA is estimated time of arrival or completion, and PTO is paid time off. Confirm the intended deadline and time zone when ambiguous.', 'WTP Learning', 'https://www.plainlanguage.gov/guidelines/', 'learning:business-shorthand:v1', UTC_TIMESTAMP(6), TRUE),
('CORPORATE_CULTURE', 'US client holidays and availability', 'Federal holidays do not guarantee that every company or client team is closed. Confirm the client’s published calendar and any coverage plan before scheduling a deadline.', 'WTP Learning', 'https://www.opm.gov/policy-data-oversight/pay-leave/federal-holidays/', 'learning:client-holiday-calendars:v1', UTC_TIMESTAMP(6), TRUE),
('CORPORATE_CULTURE', 'Keep meeting updates concise', 'Join with the agenda open, share decisions and owners, and raise blockers early. If you cannot attend, send a short update with your status and next step.', 'WTP Learning', 'https://www.plainlanguage.gov/guidelines/', 'learning:meeting-etiquette:v1', UTC_TIMESTAMP(6), TRUE);
