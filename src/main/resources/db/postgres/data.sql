INSERT INTO specialists (id, first_name, last_name) VALUES
  (1, 'Илья', 'Лебедев'),
  (2, 'Марина', 'Волкова'),
  (3, 'Антон', 'Кузнецов'),
  (4, 'Дарья', 'Орлова'),
  (5, 'Павел', 'Соколов'),
  (6, 'Елена', 'Морозова')
ON CONFLICT (id) DO NOTHING;

INSERT INTO expertises (id, name) VALUES
  (1, 'видеомонтаж'),
  (2, 'аналитика'),
  (3, 'работа с сообществом')
ON CONFLICT (id) DO NOTHING;

INSERT INTO specialist_expertises (specialist_id, expertise_id) VALUES
  (2, 1), (3, 2), (3, 3), (4, 1), (5, 2)
ON CONFLICT DO NOTHING;

INSERT INTO platforms (id, name) VALUES
  (1, 'Telegram'),
  (2, 'Короткие видео'),
  (3, 'Видеохостинг'),
  (4, 'Стриминг'),
  (5, 'Игровое сообщество'),
  (6, 'Подкаст')
ON CONFLICT (id) DO NOTHING;

INSERT INTO creators (id, first_name, last_name, alias, city, contact) VALUES
  (1, 'Алексей', 'Волков', 'Последний стабильный коммит', 'Санкт-Петербург', '@stable_commit'),
  (2, 'Анна', 'Смирнова', 'Сессия без паники', 'Москва', '@session_calm'),
  (3, 'Максим', 'Романов', 'Кооператив без связи', 'Казань', '@coop_offline'),
  (4, 'Кирилл', 'Смирнов', 'Инди на вечер', 'Псков', '@indie_evening'),
  (5, 'Мария', 'Кузнецова', 'Кампус после шести', 'Санкт-Петербург', '@campus_after6'),
  (6, 'Иван', 'Петров', 'Нейросеть так решила', 'Томск', '@ai_decided'),
  (7, 'Софья', 'Орлова', 'Мир после вайпа', 'Новосибирск', '@after_wipe'),
  (8, 'Денис', 'Морозов', 'Плейлист для лабораторной', 'Екатеринбург', '@lab_playlist'),
  (9, 'Полина', 'Соколова', 'Игры без боевого пропуска', 'Пермь', '@no_battlepass'),
  (10, 'Егор', 'Лебедев', 'Стрим без микрофона', 'Москва', '@silent_stream')
ON CONFLICT (id) DO NOTHING;

INSERT INTO channels (id, name, handle, launch_date, platform_id, creator_id) VALUES
  (1, 'Деплой в пятницу', '@friday_deploy', '2024-09-07', 1, 1),
  (2, 'Экзамен за 60 секунд', '@exam_60', '2025-08-06', 2, 2),
  (3, 'Кооператив без связи', 'coop-offline', '2024-04-17', 4, 3),
  (4, 'Лор на четыре часа', '@lore_4h', '2023-03-07', 3, 3),
  (5, 'Инди на вечер', '@indie_evening', '2025-11-30', 5, 4),
  (6, 'Кампус после шести', '@campus_after6', '2024-01-20', 1, 5),
  (7, 'Нейросеть так решила', '@ai_decided', '2025-09-04', 2, 6),
  (8, 'Матч без тильта', 'match-no-tilt', '2025-09-04', 4, 6),
  (9, 'Мир после вайпа', '@after_wipe', '2024-08-06', 5, 7),
  (10, 'Плейлист для лабораторной', '@lab_playlist', '2023-02-24', 6, 8),
  (11, 'Игры без боевого пропуска', '@no_battlepass', '2025-03-09', 3, 9),
  (12, 'Стрим без микрофона', 'silent-stream', '2024-06-24', 4, 10),
  (13, 'Архив цифрового фольклора', '@digital_folklore', '2025-06-08', 1, 10)
ON CONFLICT (id) DO NOTHING;

INSERT INTO publications (id, channel_id, publication_date, description, status) VALUES
  (1, 7, '2026-09-01', 'Пять способов проверить ответ нейросети', 'SCHEDULED'),
  (2, 8, '2026-09-02', 'Разбор патча CS2 без криков', 'SCHEDULED'),
  (3, 8, '2026-09-03', 'Почему в Dota ставят варды', 'DRAFT'),
  (4, 7, '2026-09-04', 'Шнейне, пепе: архив интернет-фольклора', 'PUBLISHED')
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('specialists', 'id'), COALESCE(MAX(id), 1), true) FROM specialists;
SELECT setval(pg_get_serial_sequence('expertises', 'id'), COALESCE(MAX(id), 1), true) FROM expertises;
SELECT setval(pg_get_serial_sequence('platforms', 'id'), COALESCE(MAX(id), 1), true) FROM platforms;
SELECT setval(pg_get_serial_sequence('creators', 'id'), COALESCE(MAX(id), 1), true) FROM creators;
SELECT setval(pg_get_serial_sequence('channels', 'id'), COALESCE(MAX(id), 1), true) FROM channels;
SELECT setval(pg_get_serial_sequence('publications', 'id'), COALESCE(MAX(id), 1), true) FROM publications;
