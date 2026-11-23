# 저장소 안의 Maven 저장소 (`lib/repo`)

Maven Central에 **같은 버전이 없는** jar만 Maven 디렉터리 구조로 둔다. `pom.xml`의 `project-local` 저장소가 이 폴더를 가리킨다.
원본 `WebContent/WEB-INF/lib`의 jar를 그대로 옮겼다(2026-11-22, `sdd/02_plan/03_architecture/07-maven.md`).

| 좌표 | 원본 파일 | Central에 없는 이유 | 없앨 단계 |
|---|---|---|---|
| `net.sf.flexjson:flexjson:1.9.2` | `flexjson.jar` (`Package-Version: 1.9.2`) | Central에는 2.0 이후만 있다. 2.x는 직렬화 결과가 다를 수 있다(`AjaxView`) | 로드맵 4단계(Jackson 2로 교체) |

DWR(`org.directwebremoting:dwr:3.0.0-rc2`)은 2026-11-23 R-022에서 REST API로 바꾸면서 지웠다(`sdd/02_plan/05_api/15-remove-dwr.md`).

새 jar를 여기에 추가하지 않는다. Central에 있는 좌표를 쓴다.
