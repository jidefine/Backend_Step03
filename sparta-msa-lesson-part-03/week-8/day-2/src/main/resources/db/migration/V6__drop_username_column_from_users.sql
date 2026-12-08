-- User 엔티티는 `name` 필드만 사용하고 `username` 컬럼은 더 이상 매핑되지 않아
-- INSERT 시 "Field 'username' doesn't have a default value" 오류가 발생한다.
ALTER TABLE users DROP COLUMN username;
