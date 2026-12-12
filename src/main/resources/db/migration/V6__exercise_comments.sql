ALTER TABLE comments ADD COLUMN exercise_id BIGINT REFERENCES exercises(id) ON DELETE CASCADE;
ALTER TABLE comments ALTER COLUMN lesson_id DROP NOT NULL;
ALTER TABLE comments ADD CONSTRAINT ck_comment_target CHECK ((lesson_id IS NOT NULL AND exercise_id IS NULL) OR (lesson_id IS NULL AND exercise_id IS NOT NULL));
CREATE INDEX idx_comments_exercise_created ON comments(exercise_id, created_at);
