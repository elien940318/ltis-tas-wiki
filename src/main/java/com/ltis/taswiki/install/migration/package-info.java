/**
 * 자바로 쓴 Flyway 마이그레이션(SQL 마이그레이션은 src/main/resources/db/migration).
 *
 * <p>하는 일: 자바로 쓴 Flyway 마이그레이션. 지금은 옛 비밀번호를 BCrypt로 바꾸는 {@code V2__bcrypt_passwords}(R-018) 하나다. SQL 마이그레이션은
 * {@code src/main/resources/db/migration}에 있다.</p>
 *
 * <p>규칙: 이미 커밋한 V 파일은 고치지 않고 새 {@code V<N>__*}를 더한다. 규칙: {@code sdd/01_planning/04_data/schema-management.md}.</p>
 */
package com.ltis.taswiki.install.migration;
