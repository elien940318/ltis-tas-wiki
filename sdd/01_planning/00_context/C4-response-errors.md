# C4 응답·오류 규약

REST API의 요청·응답과 오류 화면 규칙이다. 컨텍스트 팩 항목 C4(R-060), 색인은 `sdd/01_planning/00_context/README.md`. 응답 형식·오류 코드·API 목록의 원문은 `sdd/01_planning/05_api/api-conventions.md`이고, 여기에는 어기면 사고가 나는 규칙만 둔다.

- **C4-01** **REST API(`/api/**`)는 회원 번호를 요청 값으로 받지 않고 로그인 세션(`@LoginUser`)에서 가져온다. 도메인 객체(`WeUser` 등)를 그대로 내보내지 않는다**(비밀번호 저장 값이 들어 있다. DWR이 이렇게 해서 당시의 복호화할 수 있는 암호문과 키를 노출했다, R-022). 규칙은 `sdd/01_planning/05_api/api-conventions.md`.
- **C4-02** **오류 화면은 `/error`(`ErrorPageController`) 하나다(R-044, 48).** 화면 요청의 예외·접근 거부는 `sendError(상태)`로 넘기고(안내 문구는 요청 속성 `message`), 원래 주소가 `/api/**`이면 JSON이다. 뷰 리졸버·JSP가 없으니 컨트롤러는 JSON·`redirect:`·직접 쓰기만 한다.
