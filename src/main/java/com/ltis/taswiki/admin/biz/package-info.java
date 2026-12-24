/**
 * 관리자 공간·위키·키워드: 업무 로직(BIZ) (R-092).
 *
 * <p>하는 일: 관리자 화면과 다른 기능이 함께 쓰는 공간·위키·키워드 업무 로직: 공간 수정·삭제({@code AdminSpaceBIZ}), 태그 삭제({@code AdminKeywordBIZ}),
 * 위키 여러 개·한 개 삭제와 상태 바꾸기({@code AdminWikiBIZ}). {@code AdminContentBIZ}와 위키 삭제({@code WikiDeleteBIZ})가 부른다.</p>
 *
 * <p>흐름: 공통 매퍼({@code web.common.biz.dao})와 자체 ORM을 쓰는 옛 방식이 남아 있다(코드 목록의 {@code 옛 구조}). 고칠 때 표준
 * 구조({@code sdd/01_planning/03_architecture/application-layering.md})에 맞춘다. 트랜잭션은 부르는 쪽 SVCImpl이 연다.</p>
 */
package com.ltis.taswiki.admin.biz;
