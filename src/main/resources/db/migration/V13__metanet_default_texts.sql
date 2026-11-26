-- V13 원본 기본 데이터의 화면 문구를 metanet으로 (R-032, 2026-11-26, sdd 53-metanet-naming)
-- 사용자 요구: 원본 프로젝트 이름(GLiDER, 글라이더) 표기를 metanet으로 바꾼다. V1이 넣은 기본 공간·기본 그룹 설명이 화면에 보인다.
-- 원래 문구 그대로인 행만 바꾼다(관리자가 고친 값은 그대로). 원본을 가리키는 기술 값(문서 형식 'GLIDER', WE_GLIDER_BACKUP, DB 이름)은 사용자 결정으로 바꾸지 않는다.

UPDATE WE_SPACE
   SET WE_SPACE_DESC = 'metanet 위키 기본 공간입니다. metanet 위키의 전체적인 사용방법과 위키의 작성방법, 사이트 운영정책에 대해서 설명합니다.'
 WHERE WE_SPACE_DESC = 'GLiDER™ Wiki 기본 공간입니다. 글라이더 위키의 전체적인 사용방법과 위키의 작성방법, 사이트 운영정책에 대해서 설명합니다.';

UPDATE WE_GROUP_INFO
   SET WE_GROUP_INFO = 'metanet 위키 기본 그룹(삭제불가)'
 WHERE WE_GROUP_INFO IN ('글라이더 위키 기본 그룹(삭제불가) ', '글라이더 위키 기본 그룹(삭제불가)');
