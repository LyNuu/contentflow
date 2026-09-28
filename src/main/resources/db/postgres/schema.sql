CREATE TABLE IF NOT EXISTS specialists (
  id SERIAL PRIMARY KEY,
  first_name VARCHAR(30),
  last_name VARCHAR(30)
);
CREATE INDEX IF NOT EXISTS specialists_last_name ON specialists (last_name);

CREATE TABLE IF NOT EXISTS expertises (
  id SERIAL PRIMARY KEY,
  name VARCHAR(80)
);
CREATE INDEX IF NOT EXISTS expertises_name ON expertises (name);

CREATE TABLE IF NOT EXISTS specialist_expertises (
  specialist_id INTEGER NOT NULL REFERENCES specialists (id),
  expertise_id INTEGER NOT NULL REFERENCES expertises (id),
  PRIMARY KEY (specialist_id, expertise_id)
);

CREATE TABLE IF NOT EXISTS platforms (
  id SERIAL PRIMARY KEY,
  name VARCHAR(80)
);
CREATE INDEX IF NOT EXISTS platforms_name ON platforms (name);

CREATE TABLE IF NOT EXISTS creators (
  id SERIAL PRIMARY KEY,
  first_name VARCHAR(30),
  last_name VARCHAR(30),
  alias VARCHAR(255),
  city VARCHAR(80),
  contact VARCHAR(80)
);
CREATE INDEX IF NOT EXISTS creators_last_name ON creators (last_name);

CREATE TABLE IF NOT EXISTS channels (
  id SERIAL PRIMARY KEY,
  name VARCHAR(80),
  handle VARCHAR(100),
  launch_date DATE,
  platform_id INTEGER NOT NULL REFERENCES platforms (id),
  creator_id INTEGER REFERENCES creators (id),
  CONSTRAINT unique_creator_channel_name UNIQUE (creator_id, name)
);
CREATE INDEX IF NOT EXISTS channels_name ON channels (name);

CREATE TABLE IF NOT EXISTS publications (
  id SERIAL PRIMARY KEY,
  channel_id INTEGER REFERENCES channels (id),
  publication_date DATE,
  description VARCHAR(255),
  status VARCHAR(24) NOT NULL
);
CREATE INDEX IF NOT EXISTS publications_channel_id ON publications (channel_id);
