// 최근 개선(R-062~R-071) 시험용 위키 묶음 (R-074, 2026-12-09 sdd 73-recent-test-data). make.js가 MODE=recent일 때 부른다.
// 공간 4개를 만들고 기능마다 문서를 넣는다. 코드 강조 언어별·diff, 다크 모드 점검, 표 붙여 넣기 원본, 접기·이미지 크게 보기·태그 자동완성·임시 저장,
// 위키 이동(트리·딸린 데이터·권한), 그룹 공간(그룹 관리자 이동 R-067, 그룹 권한 회수 R-068).
// tester1의 등급을 3(그룹관리자)으로 올리고 그 사람이 관리하는 시험 그룹을 만든다(개발 DB 전용).
const F = require('./files.js');
const fence = (lang, body) => '```' + lang + '\n' + body.replace(/^\n+|\s+$/g, '') + '\n```';
const PREFIX = '[시험] 최근 개선';

// ---------- 코드 강조(R-070): 언어별 예시 ----------
const CODE = {
  java: `
package com.example.order;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** 주문 서비스(코드 강조 시험용 예시) */
@Service
public class OrderService {
    private static final int MAX_ITEMS = 50;
    private final OrderDao orderDao;

    public OrderService(OrderDao orderDao) {
        this.orderDao = orderDao;
    }

    @Transactional
    public long place(Long userIdx, List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("주문 항목이 없습니다.");
        }
        if (items.size() > MAX_ITEMS) {
            throw new IllegalStateException("항목은 " + MAX_ITEMS + "개까지입니다.");
        }
        Order order = new Order(userIdx, LocalDate.now());
        items.forEach(order::add);
        return orderDao.insert(order); // 새 주문 번호
    }

    public Optional<Order> find(long orderIdx) {
        return Optional.ofNullable(orderDao.select(orderIdx));
    }
}`,
  sql: `
-- 공간별 최근 30일 위키 수(코드 강조 시험용)
SELECT s.WE_SPACE_IDX AS spaceIdx,
       s.WE_SPACE_NAME AS spaceName,
       COUNT(w.WE_WIKI_IDX) AS wikiCount,
       MAX(w.WE_INS_DATE)   AS lastDate
  FROM WE_SPACE s
  LEFT JOIN WE_WIKI w
    ON w.WE_SPACE_IDX = s.WE_SPACE_IDX
   AND w.WE_USE_YN = 'Y'
   AND w.WE_INS_DATE >= DATE_SUB(NOW(), INTERVAL 30 DAY)
 WHERE s.WE_USE_YN = 'Y'
 GROUP BY s.WE_SPACE_IDX, s.WE_SPACE_NAME
HAVING COUNT(w.WE_WIKI_IDX) > 0
 ORDER BY wikiCount DESC
 LIMIT 10;

UPDATE WE_WIKI SET WE_WIKI_PROTECT = '1' WHERE WE_WIKI_IDX IN (101, 102);
INSERT INTO WE_TAG_INFO (WE_TAG_NAME, WE_INS_DATE) VALUES ('시험', NOW());`,
  xml: `
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<!-- 주문 매퍼(코드 강조 시험용) -->
<mapper namespace="Order">
  <resultMap id="orderMap" type="com.example.order.Order">
    <id property="orderIdx" column="ORDER_IDX"/>
    <result property="userIdx" column="USER_IDX"/>
  </resultMap>

  <select id="select" parameterType="long" resultMap="orderMap">
    SELECT ORDER_IDX, USER_IDX
      FROM T_ORDER
     WHERE ORDER_IDX = #{orderIdx}
       AND AMOUNT &gt; 0
  </select>

  <insert id="insert" useGeneratedKeys="true" keyProperty="orderIdx">
    INSERT INTO T_ORDER (USER_IDX, ORDER_DATE) VALUES (#{userIdx}, #{orderDate})
  </insert>
</mapper>`,
  html: `
<!doctype html>
<html lang="ko">
<head>
  <meta charset="utf-8">
  <title>코드 강조 시험</title>
  <style>
    .box { border: 1px solid #ccc; padding: 8px; }
  </style>
</head>
<body>
  <!-- 이 HTML은 글자로만 보여야 하고 실행되면 안 된다 -->
  <div class="box" id="main" data-role="panel">
    <h1>제목</h1>
    <button onclick="alert('실행되면 안 됨')">눌러 보기</button>
    <script>console.log("<script> 태그도 글자로");</script>
  </div>
</body>
</html>`,
  javascript: `
// 위키 목록을 불러와 제목만 모은다(코드 강조 시험용)
const BASE = '/api';

async function loadTitles(spaceIdx, { limit = 20 } = {}) {
  const res = await fetch(\`\${BASE}/spaces/\${spaceIdx}/wiki-tree\`, { credentials: 'same-origin' });
  if (!res.ok) throw new Error('불러오기 실패: ' + res.status);
  const { data } = await res.json();
  return data.slice(0, limit).map((w) => w.title?.trim() ?? '(제목 없음)');
}

loadTitles(1)
  .then((titles) => titles.forEach((t, i) => console.log(i + 1, t)))
  .catch(console.error);

export default loadTitles;`,
  typescript: `
// 화면 API 타입(코드 강조 시험용)
export interface WikiSummary {
  wikiIdx: number;
  title: string;
  tags: readonly string[];
  updatedAt?: string;
}

type Sort = 'recent' | 'title';

export function sortWikis<T extends WikiSummary>(list: T[], sort: Sort = 'recent'): T[] {
  const copy = [...list];
  return sort === 'title'
    ? copy.sort((a, b) => a.title.localeCompare(b.title, 'ko'))
    : copy.sort((a, b) => (b.updatedAt ?? '').localeCompare(a.updatedAt ?? ''));
}

enum Grade { User = 1, GroupManager = 3, Operator = 8, Admin = 9 }
const canMove = (grade: Grade): boolean => grade === Grade.Admin;`,
  json: `
{
  "success": true,
  "data": {
    "wikiIdx": 742,
    "title": "코드 강조 시험",
    "revision": 3,
    "tags": ["코드강조", "json"],
    "canMove": false,
    "parent": null,
    "size": 1.5e3
  }
}`,
  yaml: `
# docker compose 예시(코드 강조 시험용)
services:
  app:
    image: ltis-tas-wiki:latest
    ports:
      - "8080:8080"
    environment:
      DB_HOST: mysql
      DB_NAME: glider
      TASWIKI_DATA_DIR: /data
    volumes:
      - app-data:/data
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:8080/actuator/health"]
      interval: 30s
      retries: 3
volumes:
  app-data: {}`,
  bash: `
#!/bin/bash
# DB 백업과 데이터 폴더 백업을 같은 시점에(코드 강조 시험용)
set -euo pipefail
STAMP=$(date +%Y%m%d-%H%M)
OUT="/backup/\${STAMP}"
mkdir -p "$OUT"

docker compose exec -T mysql mysqldump -uroot -p"$DB_PASS" --single-transaction glider > "$OUT/db.sql"
docker run --rm -v app-data:/data -v "$OUT":/out alpine tar czf /out/data.tgz -C /data .

if [ -s "$OUT/db.sql" ]; then
  echo "백업 완료: $OUT"
else
  echo "백업 실패" >&2; exit 1
fi`,
  properties: `
# 애플리케이션 설정(코드 강조 시험용)
server.port=8080
spring.datasource.url=jdbc:mysql://mysql:3306/glider?useUnicode=true&characterEncoding=utf8
spring.datasource.hikari.maximum-pool-size=10
taswiki.data-dir=/data
taswiki.upload.max-size=10MB
# 한글 값
app.title=사내 위키
logging.level.com.ltis.taswiki=INFO`,
  python: `
# 로그에서 오류 줄 세기(코드 강조 시험용)
import re
from collections import Counter
from pathlib import Path

PATTERN = re.compile(r"\\b(ERROR|WARN)\\b\\s+(?P<logger>[\\w.]+)")

def count_levels(path: Path) -> Counter:
    counts: Counter = Counter()
    with path.open(encoding="utf-8") as f:
        for line in f:
            if m := PATTERN.search(line):
                counts[(m.group(1), m.group("logger"))] += 1
    return counts

if __name__ == "__main__":
    for (level, logger), n in count_levels(Path("app.log")).most_common(5):
        print(f"{level:5} {n:4} {logger}")`,
};

const DIFF_JAVA = `
--- a/src/main/java/com/example/order/OrderService.java
+++ b/src/main/java/com/example/order/OrderService.java
@@ -18,9 +18,12 @@ public class OrderService {
     @Transactional
     public long place(Long userIdx, List<OrderItem> items) {
-        if (items.isEmpty()) {
+        if (items == null || items.isEmpty()) {
             throw new IllegalArgumentException("주문 항목이 없습니다.");
         }
+        if (items.size() > MAX_ITEMS) {
+            throw new IllegalStateException("항목은 " + MAX_ITEMS + "개까지입니다.");
+        }
         Order order = new Order(userIdx, LocalDate.now());
-        for (OrderItem i : items) order.add(i);
+        items.forEach(order::add);
         return orderDao.insert(order);
     }`;
const DIFF_SQL = `
--- a/src/main/resources/mapper/Order.xml
+++ b/src/main/resources/mapper/Order.xml
@@ -7,6 +7,7 @@
     SELECT ORDER_IDX, USER_IDX
       FROM T_ORDER
      WHERE ORDER_IDX = #{orderIdx}
+       AND USE_YN = 'Y'
@@ -20,3 +21,3 @@
-    INSERT INTO T_ORDER (USER_IDX) VALUES (#{userIdx})
+    INSERT INTO T_ORDER (USER_IDX, ORDER_DATE) VALUES (#{userIdx}, NOW())`;

const LANG_DOCS = [
  ['Java', 'java', ['코드강조', 'Java', 'SR']],
  ['SQL', 'sql', ['코드강조', 'SQL', 'DB']],
  ['XML(MyBatis 매퍼)', 'xml', ['코드강조', 'XML', 'MyBatis']],
  ['HTML(글자로만 보여야 함)', 'html', ['코드강조', 'HTML', '보안']],
  ['JavaScript', 'javascript', ['코드강조', 'JavaScript']],
  ['TypeScript', 'typescript', ['코드강조', 'TypeScript']],
  ['JSON', 'json', ['코드강조', 'JSON', 'API']],
  ['YAML', 'yaml', ['코드강조', 'YAML', '배포']],
  ['Bash', 'bash', ['코드강조', 'Bash', '운영']],
  ['Properties', 'properties', ['코드강조', '설정']],
  ['Python', 'python', ['코드강조', 'Python']],
];
const SAMPLE_KEY = { java: 'java', sql: 'sql', xml: 'xml', html: 'html', javascript: 'javascript', typescript: 'typescript', json: 'json', yaml: 'yaml', bash: 'bash', properties: 'properties', python: 'python' };

function langDoc([name, lang, tags]) {
  return { title: `코드 강조 ${name}`, tags, markdown: [`# 코드 강조: ${name}`, '', `언어 이름 \`${lang}\`로 쓴 코드 블록이다. 오른쪽 위에 언어 이름과 **복사** 버튼이 보이고, 키워드·문자열·주석 색이 달라야 한다. 다크 모드에서도 읽혀야 한다.`, '', fence(lang, CODE[SAMPLE_KEY[lang]]), '', '## 확인할 것', '- 첫 줄이 들여쓰기 없이 맞는지, 끝에 빈 줄이 없는지', '- 복사 버튼을 누르고 편집기에 붙이면 원문과 같은지', '- 인쇄·HTML 저장에서 버튼이 빠지는지'].join('\n') };
}

const codeDocs = () => [
  ...LANG_DOCS.map(langDoc),
  { title: '코드 강조 별칭(js·ts·yml·sh·shell·console·py·html)', tags: ['코드강조', '별칭'], markdown: ['# 별칭으로 쓴 언어 이름', '같은 언어를 짧은 이름으로 써도 강조되어야 한다.',
      '## js', fence('js', "const a = 1; // js\nfunction f() { return 'x'; }"), '## ts', fence('ts', 'let n: number = 1;\ninterface A { b: string }'),
      '## yml', fence('yml', 'key: value\nlist:\n  - 1\n  - 2'), '## sh', fence('sh', 'echo "hello" && ls -al | grep wiki'), '## shell', fence('shell', 'for f in *.md; do wc -l "$f"; done'),
      '## console', fence('console', '$ docker compose ps\n$ docker compose logs app | tail -20'), '## py', fence('py', 'def hello(name: str) -> str:\n    return f"안녕 {name}"'),
      '## 대문자 JAVA', fence('JAVA', 'public class Upper { }')].join('\n\n') },
  { title: '코드 강조 diff(+ 초록·- 빨강·@@ 파랑)', tags: ['코드강조', 'diff', 'SR'], markdown: ['# 변경 내역(diff)', '`diff` 블록은 줄마다 배경색이 있어야 한다: `+` 초록, `-` 빨강, `@@` 파랑. `---`/`+++` 머리 줄도 색이 들어간다.', '## Java 변경', fence('diff', DIFF_JAVA), '## 매퍼 변경', fence('diff', DIFF_SQL), '## 빈 줄이 섞인 diff', fence('diff', '@@ -1,4 +1,4 @@\n 첫 줄\n\n-지운 줄\n+더한 줄\n\n 끝 줄')].join('\n\n') },
  { title: '코드 강조 안 되는 경우(모르는 언어·언어 없음)', tags: ['코드강조', '경계값'], markdown: ['# 강조하지 않는 코드', '등록하지 않은 언어와 언어 없는 블록은 **글자 그대로** 보여야 한다(자동 감지 없음). 언어 이름 표시와 복사 버튼은 있다.',
      '## go(등록 안 됨)', fence('go', 'package main\n\nimport "fmt"\n\nfunc main() {\n\tfmt.Println("hello")\n}'), '## kotlin(등록 안 됨)', fence('kotlin', 'fun main() = println("hi")'),
      '## 언어 없음', fence('', 'SELECT 1 FROM DUAL; -- 언어가 없으니 색 없음'), '## text', fence('text', '일반 글자 블록'), '## 빈 코드 블록', '```\n```', '## 들여쓰기 코드(4칸)', '    int indented = 1;\n    // 들여쓰기로 만든 코드 블록'].join('\n\n') },
  { title: '코드 강조 섞기(목록·인용·표 안, 긴 줄, 특수문자)', tags: ['코드강조', '레이아웃'], markdown: ['# 여러 자리의 코드', '## 목록 안', '1. 설정을 연다.\n2. 아래를 넣는다.\n\n   ```yaml\n   server:\n     port: 8080\n   ```\n\n3. 다시 띄운다.',
      '## 인용 안', '> 다음 명령으로 확인한다.\n>\n> ```bash\n> curl -s http://localhost:8080/actuator/health\n> ```',
      '## 표 안의 인라인 코드', '| 항목 | 값 |\n|---|---|\n| 명령 | `docker compose restart app` |\n| 쿼리 | `SELECT COUNT(*) FROM WE_WIKI` |',
      '## 아주 긴 줄(가로 스크롤)', fence('java', 'String s = "' + '가나다라마바사아자차카타파하'.repeat(30) + '";'),
      '## 꺾쇠·앰퍼샌드가 든 코드(글자 그대로)', fence('java', 'if (a < b && b > c) { list.add("<script>alert(1)</script>"); } // &amp; &lt;'),
      '## 연속된 코드 블록', fence('sql', 'SELECT 1;'), fence('sql', 'SELECT 2;'), fence('json', '{"a": [1, 2, {"b": null}]}')].join('\n\n') },
];

// SR 변경 내역 실전 예시(코드 강조·태그 자동완성 대량)
const SR_TOPICS = [
  ['로그인 실패 횟수 제한', 'java', 'LoginService.java'], ['회원 목록 정렬 오류', 'sql', 'MemberManage.xml'], ['위키 저장 시 태그 중복', 'java', 'MarkdownWikiService.java'],
  ['공간 목록 페이지 크기', 'xml', 'SpaceManage.xml'], ['첨부 파일 이름 깨짐', 'java', 'FileService.java'], ['대시보드 집계 느림', 'sql', 'Dashboard.xml'],
  ['설정 값 기본값 변경', 'properties', 'application.properties'], ['배포 스크립트 점검', 'bash', 'deploy.sh'], ['화면 정렬 함수 수정', 'typescript', 'sort.ts'],
  ['API 응답 필드 추가', 'json', 'response.json'], ['로그 분석 스크립트', 'python', 'logcount.py'], ['헬스 체크 주기 조정', 'yaml', 'docker-compose.yml'],
];
const srDocs = () => SR_TOPICS.map(([topic, lang, file], i) => {
  const no = `SR-2026-${String(1201 + i).padStart(4, '0')}`;
  return { title: `${no} ${topic}`, tags: ['SR', no.slice(0, 7), lang === 'sql' || lang === 'xml' ? 'DB' : '개발', i % 2 ? 'Release' : 'release'],
    markdown: [`# ${no} ${topic}`, '', '| 항목 | 내용 |\n|---|---|\n| SR 번호 | ' + no + ' |\n| 대상 파일 | `' + file + '` |\n| 담당 | 개발 |\n| 상태 | ' + ['완료', '검토', '진행'][i % 3] + ' |',
      '', '## 변경 내용', fence('diff', `--- a/${file}\n+++ b/${file}\n@@ -10,3 +10,4 @@\n 유지되는 줄\n-옛 처리 ${i}\n+새 처리 ${i}\n+추가 처리 ${i}`),
      '', '## 바꾼 뒤 코드', fence(lang, CODE[lang].split('\n').slice(0, 14).join('\n')),
      '', '<details><summary>테스트 로그(접기)</summary>\n\n```console\n$ mvn test\nTests run: ' + (100 + i) + ', Failures: 0, Errors: 0, Skipped: 0\nBUILD SUCCESS\n```\n\n</details>'].join('\n') };
});

// ---------- 다크 모드(R-071) ----------
const darkDoc = { title: '다크 모드 점검: 본문 요소 모음', tags: ['다크모드', '화면점검'], files: [
    { name: '다크-투명.png', type: 'image/png', data: () => F.transparent(300, 200) },
    { name: '다크-체크무늬.png', type: 'image/png', data: () => F.checker(480, 240, 24) },
  ], markdown: (u) => ['# 다크 모드 점검', '헤더 아랫줄 맨 오른쪽 해·달 토글을 어둡게(달 쪽)로 바꾸고 아래 요소가 모두 읽히는지 본다. 다시 해 쪽으로 돌아온다.',
    '## 글자', '보통 글자, **굵게**, *기울임*, ~~취소선~~, `인라인 코드`, [링크](/app/spaces), <kbd>Ctrl</kbd>+<kbd>Z</kbd>, 각주[^d]',
    '## 알림 5종', '> [!NOTE]\n> 참고', '> [!TIP]\n> 팁', '> [!IMPORTANT]\n> 중요', '> [!WARNING]\n> 경고', '> [!CAUTION]\n> 주의',
    '## 인용', '> 인용 글\n>> 중첩 인용',
    '## 표', '| 왼쪽 | 가운데 | 오른쪽 |\n|:---|:---:|---:|\n| 짝 | 줄 | 1 |\n| 홀 | 줄 | 2 |\n| 짝 | 줄 | 3 |',
    '## 목록', '- [x] 끝난 일\n- [ ] 남은 일\n  - 하위 항목', '## 코드와 diff', fence('java', 'public class Dark { String mode = "dark"; }'), fence('diff', '@@ -1 +1 @@\n-light\n+dark'),
    '## Mermaid(흰 바탕 상자)', fence('mermaid', 'flowchart LR\n  A[밝게] -->|전환| B[어둡게]\n  B -->|전환| A'),
    '## 이미지(투명 PNG, 체크무늬)', `![투명](${u[0].url})`, `![체크무늬](${u[1].url})`,
    '## 접기', '<details><summary>펼쳐 보기</summary>\n\n접힌 내용도 어두운 색이어야 한다.\n\n</details>', '---', '[^d]: 각주도 읽혀야 한다.'].join('\n\n') };
const darkDoc2 = { title: '다크 모드 점검: 인쇄·HTML 저장은 밝게', tags: ['다크모드', '내보내기'], markdown: () => ['# 인쇄·HTML 저장', '어둡게 보기 상태에서 **인쇄**를 누르면 미리보기는 밝게 나와야 하고, 창을 닫으면 다시 어둡게 돌아와야 한다.', '**HTML 저장** 파일을 열면 밝은 색이다.', '', '| 항목 | 기대 |\n|---|---|\n| 인쇄 미리보기 | 밝음 |\n| 인쇄 뒤 화면 | 어두움 |\n| HTML 저장 | 밝음, 코드 색 유지 |', '', fence('sql', 'SELECT * FROM WE_WIKI WHERE WE_WIKI_IDX = 1;'), '', '> [!TIP]\n> 로그인·가입 화면은 늘 밝다.'].join('\n') };

// ---------- 표 붙여 넣기(R-069) ----------
const TSV = ['번호\t시험 항목\t기대 결과\t결과\t비고', '1\t로그인\t대시보드로 이동\t통과\t', '2\t위키 저장\t리비전 1 증가\t통과\t태그 2개', '3\t파이프 a|b 포함\t\\| 로 바뀜\t실패\t재확인', '4\t"줄바꿈\n있는 칸"\t<br>로 바뀜\t통과\t엑셀 따옴표 칸', '5\t\t빈 칸 유지\t보류\t'].join('\n');
const pasteDocs = () => [
  { title: '표 붙여 넣기 연습 1: 엑셀 형식(탭) 원본', tags: ['표붙여넣기', '엑셀'], markdown: () => ['# 엑셀 형식 원본', '아래 코드 블록의 **복사** 버튼을 누르고, 아무 위키의 편집기에 붙여 넣는다. 탭으로 나뉜 줄이 **마크다운 표**로 바뀌어야 한다.', '', '1. 첫 줄이 머리글이 된다.\n2. `a|b`의 파이프는 `\\|`로 바뀐다.\n3. 따옴표로 감싼 칸 안의 줄바꿈은 `<br>`가 된다.\n4. **Ctrl+Z 한 번**이면 원래 탭 글자로 돌아온다.', '', fence('text', TSV), '', '> [!NOTE]\n> 실제 엑셀에서 칸을 골라 복사해 붙여도 같다. 엑셀이 그림을 함께 넣어도 표가 먼저다.'].join('\n') },
  { title: '표 붙여 넣기 연습 2: 화면의 표(HTML) 원본', tags: ['표붙여넣기', 'HTML'], markdown: () => ['# HTML 표 원본', '이 화면에서 **표만** 마우스로 끌어 골라 복사하고 편집기에 붙여 넣는다. 표 밖 글이 함께 골라지면 바꾸지 않는다(그대로 붙음).', '',
      '| 화면 ID | 화면 이름 | 담당 | 진행률 |\n|---|---|---|---:|\n| SCR-001 | 로그인 | 김개발 | 100% |\n| SCR-002 | 대시보드 | 이화면 | 80% |\n| SCR-003 | 위키 보기 (a\\|b) | 박기획 | 60% |\n| SCR-004 | 관리자 |  | 0% |', '',
      '## 웹 페이지·워드 표', '다른 프로그램(워드, 웹 페이지, 메일)의 표를 복사해 붙여도 같은 결과여야 한다. 병합 셀(`rowspan`)은 아래 줄 칸이 당겨질 수 있다(알려진 제약).'].join('\n') },
  { title: '표 붙여 넣기 연습 3: 코드 블록 안에서는 바꾸지 않음', tags: ['표붙여넣기', '경계값'], markdown: () => ['# 코드 블록 안 붙여 넣기', '편집기에서 아래처럼 코드 블록을 열고 **그 안에** 연습 1의 탭 글자를 붙여 넣는다. 표로 바뀌지 않고 탭 글자 그대로여야 한다.', '', '````text\n```text\n(여기에 붙여 넣기)\n```\n````', '', '- 한 줄짜리 글(탭 없음)도 그대로 붙어야 한다.', '- 그림 파일만 붙이면 전처럼 업로드된다.'].join('\n') },
];

// ---------- 접기·이미지 크게 보기·태그 자동완성·임시 저장(R-062~R-065) ----------
const zoomDoc = { title: '이미지 크게 보기 연습(큰 그림·긴 그림·링크 그림)', tags: ['이미지', '크게보기'], files: [
    { name: '크게보기-2400x1600.png', type: 'image/png', data: () => F.gradient(2400, 1600) },
    { name: '크게보기-세로.png', type: 'image/png', data: () => F.checker(300, 2200, 30) },
    { name: '크게보기-가로.png', type: 'image/png', data: () => F.checker(2800, 260, 26) },
    { name: '크게보기-작은.png', type: 'image/png', data: () => F.gradient(80, 80) },
  ], markdown: (u) => ['# 이미지 크게 보기', '본문 그림을 누르면 창에서 크게 보인다. 처음에는 창 너비에 맞추고(원본보다 키우지 않음), **원본·확대·축소**(10~400%)가 된다.',
    '## 큰 그림(2400×1600)', `![큰 그림](${u[0].url})`, '## 세로로 긴 그림', `![세로](${u[1].url})`, '## 가로로 긴 그림', `![가로](${u[2].url})`,
    '## 작은 그림(원본보다 키우지 않음)', `![작은](${u[3].url})`, '## 링크로 감싼 그림(크게 보기 대신 링크로 이동)', `[![링크 그림](${u[3].url})](/app/spaces)`,
    '## 표 안 그림', `| 그림 | 설명 |\n|---|---|\n| ![표 안](${u[3].url}) | 눌러 크게 |`].join('\n\n') };
const LOG = Array.from({ length: 40 }, (_, i) => `2026-12-09 10:${String(i).padStart(2, '0')}:00.000 ${i % 7 ? 'INFO ' : 'ERROR'} [http-nio-8080-exec-${i % 10}] c.l.t.web.Wiki : 요청 ${i}`).join('\n');
const foldDoc = { title: '접기 블록 연습(로그·증적)', tags: ['접기', '증적'], markdown: () => ['# 접기 블록', '툴바 **접기** 버튼은 아래 같은 `<details><summary>` 틀을 넣는다.',
    '<details><summary>앱 로그 40줄</summary>\n\n```console\n' + LOG + '\n```\n\n</details>',
    '<details open><summary>처음부터 펼친 블록(open)</summary>\n\n- 항목 1\n- 항목 2\n\n</details>',
    '<details><summary>표가 든 블록</summary>\n\n| 시험 | 결과 |\n|---|---|\n| B4 | 통과 |\n| F48 | 통과 |\n\n</details>',
    '<details><summary>바깥</summary>\n\n<details><summary>안쪽(중첩)</summary>\n\n안쪽 내용\n\n</details>\n\n</details>',
    '<details><summary>그림 대신 다이어그램</summary>\n\n```mermaid\nsequenceDiagram\n  사용자->>화면: 펼치기\n  화면-->>사용자: 내용\n```\n\n</details>'].join('\n\n') };
const tagDoc = { title: '태그 자동완성 연습', tags: ['태그', 'Spring', 'React', 'SR'], markdown: () => ['# 태그 자동완성', '편집 화면의 태그 칸에 글자를 넣으면 기존 태그를 **문서 수가 많은 순**으로 10개까지 제안한다.', '',
    '| 넣어 볼 글자 | 기대 |\n|---|---|\n| `sr` | `SR`과 `SR-2026`(이 묶음의 SR 문서 12개) |\n| `rel` | `Release`·`release`가 따로 있다(옛 데이터 상황). 새로 넣을 때 대소문자만 다르면 기존 표기로 들어간다 |\n| `spring` | 기존 표기 `Spring`으로 들어간다 |\n| `코드` | `코드강조` |\n| `표` | `표붙여넣기` |', '',
    '> [!NOTE]\n> 이 묶음은 `코드강조`·`SR`·`다크모드`·`표붙여넣기`·`이동시험` 태그를 여러 문서에 붙였다.'].join('\n') };
const draftDoc = { title: '임시 저장 연습 방법', tags: ['임시저장', '편집기'], markdown: () => ['# 임시 저장(브라우저)', '1. 이 문서의 **수정**을 누르고 본문에 글을 더 쓴다(1초 멈추면 이 브라우저에 임시 저장).\n2. 저장하지 않고 탭을 닫는다.\n3. 다시 **수정**을 열면 *불러오기·버리기*를 묻는다.\n4. 다른 사람(다른 계정)이 그 사이 이 문서를 고쳤다면 덮어쓰기 경고가 나온다.\n5. 로그아웃하면 이 브라우저의 임시 저장본이 모두 지워진다. 14일이 지나도 지워진다.', '',
    '> [!WARNING]\n> 임시 저장은 브라우저에만 있다. 다른 PC·브라우저에서는 보이지 않는다.', '', '## 연습용 빈 칸', '(여기에 글을 써 본다)'].join('\n') };

// ---------- 위키 이동(R-066·R-067) ----------
function moveDoc(title, desc, extra = []) {
  return ['# ' + title, '', desc, '', ...extra, '', '> [!NOTE]\n> 이동 시험 문서다. 보기 화면의 **이동** 버튼으로 다른 부모나 다른 공간으로 옮긴다. 하위 글은 원래 모양대로 따라가고 첨부·댓글·태그·리비전·즐겨찾기는 위키를 따라간다.'].join('\n');
}

module.exports = async function recent({ sessions, admin, count, fail }) {
  const by = (id) => sessions.find((s) => s.id.startsWith(id + '@'));
  const user = by('user'), tester = by('tester1');
  if (!user || !tester) throw new Error('user·tester1 계정 로그인이 필요합니다');
  const list = await admin.api('GET', '/api/spaces?scope=all');
  const exists = (list.data || []).filter((s) => String(s.name || '').startsWith(PREFIX));
  if (exists.length && process.env.FORCE !== '1') { console.log(`이미 "${PREFIX}" 공간 ${exists.length}개가 있어 멈춥니다(FORCE=1이면 더 만듦)`); process.exit(2); }

  // tester1을 등급 3(그룹관리자)으로. 등급은 다시 로그인해야 세션에 반영된다
  const td = await admin.api('GET', `/api/admin/users/${tester.me.userIdx}`);
  const tdv = (td.data && (td.data.user || td.data)) || {};
  const up = await admin.api('PUT', `/api/admin/users/${tester.me.userIdx}`, { grade: 3, techYn: tdv.techYn || 'N', point: tdv.point || 0 });
  if (!up.ok) fail('tester1 등급 3', up); else { await tester.login(); console.log('     tester1 등급 → 3(그룹관리자), 다시 로그인'); }

  // 시험 그룹(관리자 tester1, 회원 tester1·user)
  const g = await admin.api('POST', '/api/admin/groups', { name: '[시험] 최근 개선 그룹', type: '0', info: 'R-067 그룹 관리자 이동·R-068 그룹 권한 회수 시험(R-074)', ownerIdx: tester.me.userIdx });
  let groupIdx = null;
  if (!g.ok) fail('그룹', g); else {
    groupIdx = g.data.groupIdx;
    const gu = await admin.api('POST', `/api/admin/groups/${groupIdx}/users`, { userIdxs: [user.me.userIdx, tester.me.userIdx] });
    if (!gu.ok) fail('그룹 회원', gu);
    console.log(`     그룹 ${groupIdx}: 관리자 tester1, 회원 user·tester1`);
  }

  const space = async (suffix, desc, view, edit, groupMembers) => {
    const members = groupMembers ? [user.me.userIdx, tester.me.userIdx] : [];
    const form = { name: `${PREFIX} ${suffix}`, description: desc, exposed: true, viewPrivacy: view, editPrivacy: edit,
      viewGroups: view === 'GROUP' && groupIdx ? [groupIdx] : [], viewUsers: view === 'ALLGROUP' ? [] : members,
      editGroups: edit === 'GROUP' && groupIdx ? [groupIdx] : [], editUsers: edit === 'ALLGROUP' ? [] : members };
    const r = await admin.api('POST', '/api/spaces', form);
    if (!r.ok) { fail('공간 ' + form.name, r); return null; }
    count.spaces++; console.log(`     공간 ${r.data.spaceIdx}: ${form.name} (보기 ${view}·수정 ${edit})`);
    return r.data.spaceIdx;
  };
  const A = await space('A 기능 확인', '코드 강조·다크 모드·표 붙여 넣기·접기·이미지·태그·임시 저장·이동 시험 문서(R-074)', 'ALLGROUP', 'ALLGROUP');
  const B = await space('B 이동 받는 공간', '다른 공간으로 옮기기 시험(모두 수정 가능)', 'ALLGROUP', 'ALLGROUP');
  const C = await space('C 관리자만 수정', '옮길 공간의 수정 권한이 없으면 이동할 수 없음을 확인(관리자만 수정)', 'ALLGROUP', 'USER');
  const D = groupIdx ? await space('D 그룹 공간', '그룹 관리자(tester1) 이동 권한, 그룹에서 빼면 권한 회수 시험', 'GROUP', 'GROUP', true) : null;
  if (!A || !B || !C) return;

  const made = [];
  const create = async (author, spaceIdx, doc, parentIdx) => {
    const ups = [];
    for (const f of doc.files || []) {
      const r = await author.upload(f);
      if (!r.ok) { fail('첨부 ' + f.name, r); return null; }
      count.uploads++; ups.push({ url: r.data.url, name: f.name, saveName: r.data.saveName });
    }
    const md = typeof doc.markdown === 'function' ? doc.markdown(ups) : doc.markdown;
    const req = { title: doc.title, markdown: md, tags: doc.tags || [], uploads: ups.map((x) => x.saveName) };
    if (parentIdx) req.parentIdx = parentIdx;
    const r = await author.api('POST', `/api/spaces/${spaceIdx}/wikis`, req);
    if (!r.ok) { fail('위키 ' + doc.title.slice(0, 40), r); return null; }
    count.wikis++; count.cases++; if (parentIdx) count.children++;
    made.push({ idx: r.data.wikiIdx, title: doc.title, spaceIdx, author: author.id.split('@')[0] });
    return r.data.wikiIdx;
  };
  const comment = async (who, wikiIdx, text) => { const r = await who.api('POST', `/api/wikis/${wikiIdx}/comments`, { text }); if (r.ok) count.comments++; else fail('댓글', r); };
  const revise = async (who, wikiIdx, title, markdown, tags, base, reason) => {
    const r = await who.api('PUT', `/api/wikis/${wikiIdx}`, { title, markdown, tags, baseRevision: base, editReason: reason });
    if (!r.ok) fail('수정 ' + title, r); return r.ok;
  };

  // 공간 A: 기능 문서(글쓴이를 돌아가며)
  const writers = [admin, user, tester];
  const featureDocs = [...codeDocs(), darkDoc, darkDoc2, ...pasteDocs(), zoomDoc, foldDoc, tagDoc, draftDoc];
  const groupTop = {};
  for (let i = 0; i < featureDocs.length; i++) {
    const d = featureDocs[i];
    // 같은 기능 문서는 묶음 문서(맨 위 글) 아래 하위 글로 넣어 트리에서 모아 본다
    const key = d.tags[0];
    if (!groupTop[key]) {
      const label = { 코드강조: '코드 강조(R-070)', 다크모드: '다크 모드(R-071)', 표붙여넣기: '표 붙여 넣기(R-069)' }[key];
      if (label) groupTop[key] = await create(admin, A, { title: `묶음: ${label}`, tags: [key], markdown: `# ${label}\n\n이 문서의 하위 글이 ${label} 시험 문서다. 왼쪽 트리에서 펼쳐 본다.` });
    }
    await create(writers[i % writers.length], A, d, groupTop[key] || null);
  }
  const srTop = await create(admin, A, { title: '묶음: SR 변경 내역(코드 강조·태그 실전 예시)', tags: ['SR'], markdown: '# SR 변경 내역\n\n하위 글 12개가 SR 문서 형식(표·diff·코드·접기 로그)이다. 태그 `SR`, `SR-2026`, `Release`/`release`.' });
  const srs = srDocs();
  for (let i = 0; i < srs.length; i++) await create(writers[i % writers.length], A, srs[i], srTop);

  // 공간 A: 이동 시험 트리
  const pa = await create(user, A, { title: '이동 시험 — 부모 A(user 작성)', tags: ['이동시험'], markdown: moveDoc('부모 A', 'user가 쓴 맨 위 글. 하위 글 A-1·A-2와 손자 글이 있다. 통째로 공간 B로 옮기거나 부모 B 아래로 옮겨 본다.') });
  const a1 = await create(user, A, { title: '이동 시험 — A-1(첨부·댓글·리비전 3·즐겨찾기)', tags: ['이동시험', '딸린데이터'], files: [{ name: '이동-첨부.png', type: 'image/png', data: () => F.checker(320, 160, 20) }, { name: '이동-첨부.txt', type: 'text/plain', data: () => Buffer.from('이동해도 이 첨부가 따라가야 한다\n', 'utf8') }],
    markdown: (u) => moveDoc('A-1', '딸린 데이터가 많은 문서. 옮긴 뒤 첨부 2개·댓글 2개·태그·리비전 3개·즐겨찾기가 그대로인지 본다.', [`![첨부 그림](${u[0].url})`, '', `[첨부 글](${u[1].url})`]) }, pa);
  const a2 = await create(user, A, { title: '이동 시험 — A-2', tags: ['이동시험'], markdown: moveDoc('A-2', 'A의 두 번째 하위 글.') }, pa);
  if (a1) {
    await create(user, A, { title: '이동 시험 — A-1-가(손자 글)', tags: ['이동시험'], markdown: moveDoc('A-1-가', '손자 글. 부모 A를 옮기면 함께 간다.') }, a1);
    await create(admin, A, { title: '이동 시험 — A-1-나(손자 글, admin 작성)', tags: ['이동시험'], markdown: moveDoc('A-1-나', '남(admin)이 쓴 손자 글. 하위 글은 작성자와 상관없이 부모를 따라간다.') }, a1);
    const w = await user.api('GET', `/api/wikis/${a1}`);
    const base = (w.data && w.data.revision) || 1;
    const title = '이동 시험 — A-1(첨부·댓글·리비전 3·즐겨찾기)';
    const md0 = (w.data && w.data.markdown) || '';
    if (await revise(user, a1, title, md0 + '\n\n## 수정 1\n첫 번째 수정.', ['이동시험', '딸린데이터'], base, '리비전 2: 문단 추가')) {
      await revise(admin, a1, title, md0 + '\n\n## 수정 1\n첫 번째 수정.\n\n## 수정 2\nadmin이 고침.', ['이동시험', '딸린데이터', '리비전'], base + 1, '리비전 3: admin 수정');
    }
    await comment(admin, a1, '옮긴 뒤에도 이 댓글이 보여야 합니다.');
    await comment(tester, a1, '두 번째 댓글(tester1).');
    for (const s of [user, admin]) { const f = await s.api('POST', `/api/wikis/${a1}/favorite`); if (!f.ok) fail('즐겨찾기', f); }
  }
  if (a2) await create(tester, A, { title: '이동 시험 — A-2-가(손자 글, tester1 작성)', tags: ['이동시험'], markdown: moveDoc('A-2-가', 'A-2의 하위 글.') }, a2);
  const pb = await create(admin, A, { title: '이동 시험 — 부모 B(admin 작성)', tags: ['이동시험'], markdown: moveDoc('부모 B', 'admin이 쓴 맨 위 글. user는 이 글을 옮길 수 없다(처음 쓴 사람이 아님, 등급 1). 다른 문서를 이 아래로 옮겨 오는 것은 된다.') });
  if (pb) await create(admin, A, { title: '이동 시험 — B-1', tags: ['이동시험'], markdown: moveDoc('B-1', '부모 B의 하위 글.') }, pb);
  await create(user, A, { title: '이동 시험 — 혼자 있는 문서(user 작성)', tags: ['이동시험'], markdown: moveDoc('혼자 있는 문서', '하위 글이 없는 맨 위 글. 부모 A 아래, 공간 B, 공간 C(실패해야 함)로 옮겨 본다.') });
  await create(admin, A, { title: '이동 시험 — 남의 문서(admin 작성, user는 이동 버튼 없음)', tags: ['이동시험', '권한'], markdown: moveDoc('남의 문서', 'user로 로그인하면 이동 버튼이 보이지 않아야 한다. admin(등급 9)은 보인다.') });

  // 공간 B·C
  const pc = await create(user, B, { title: '이동 받는 곳 — 부모 C(user 작성)', tags: ['이동시험'], markdown: moveDoc('부모 C', '공간 B의 맨 위 글. 공간 A의 문서를 이 아래로 옮겨 본다.') });
  if (pc) await create(user, B, { title: '이동 받는 곳 — C-1', tags: ['이동시험'], markdown: moveDoc('C-1', '부모 C의 하위 글.') }, pc);
  await create(admin, C, { title: '관리자만 수정하는 공간 안내', tags: ['이동시험', '권한'], markdown: moveDoc('공간 C', '이 공간은 admin만 수정할 수 있다. user가 자기 문서를 이 공간으로 옮기려 하면 옮길 공간 목록에 나오지 않거나 거절되어야 한다.') });

  // 공간 D(그룹 공간): user가 쓴 문서를 그룹 관리자 tester1이 옮길 수 있다(R-067). user를 그룹에서 빼면 이 공간이 안 보인다(R-068)
  if (D) {
    const d1 = await create(user, D, { title: '그룹 문서 — user 작성 1(그룹 관리자가 옮길 수 있음)', tags: ['이동시험', '그룹'], markdown: moveDoc('그룹 문서 1', 'user가 쓴 문서. tester1(등급 3, 이 그룹의 관리자)로 로그인하면 이동 버튼이 보여야 한다(R-067).') });
    if (d1) await create(user, D, { title: '그룹 문서 — user 작성 1의 하위 글', tags: ['이동시험', '그룹'], markdown: moveDoc('하위 글', '부모와 함께 옮겨진다.') }, d1);
    await create(tester, D, { title: '그룹 문서 — tester1(그룹 관리자) 작성', tags: ['그룹'], markdown: moveDoc('그룹 관리자 문서', 'tester1이 쓴 문서.') });
    await create(admin, D, { title: '그룹 공간 시험 방법(R-067·R-068)', tags: ['그룹', '권한'], markdown: ['# 그룹 공간 시험 방법', '', '| 단계 | 계정 | 기대 |\n|---|---|---|\n| 1 | tester1 | "그룹 문서 — user 작성 1"에 **이동** 버튼이 보인다(그룹 관리자, R-067) |\n| 2 | user | 같은 문서에 이동 버튼이 보인다(처음 쓴 사람) |\n| 3 | admin | 관리자 → 그룹 → "[시험] 최근 개선 그룹"에서 user를 뺀다 |\n| 4 | user | 이 공간이 목록에서 사라지고 주소로 열면 403(권한 회수, R-068) |\n| 5 | admin | user를 다시 넣으면 다시 보인다 |', '', '> [!WARNING]\n> 그룹을 지우면 tester1의 이동 권한과 회원 모두의 이 공간 권한이 없어진다. 시험 뒤에는 그룹을 되살릴 수 없으니 회원 빼기·넣기로 시험한다.'].join('\n') });
  }

  // 공간 A 맨 위에 안내 문서(링크 모음)
  const link = (m) => `[${m.title}](/app/wikis/${m.idx})`;
  const pick = (re) => made.filter((m) => re.test(m.title)).map((m) => `- ${link(m)} (${m.author})`).join('\n');
  await create(admin, A, { title: '00 최근 개선 시험 안내(먼저 읽기)', tags: ['시험안내'], markdown: ['# 최근 개선 시험 안내', '', '시험 데이터 도구(`sdd/99_toolchain/testdata`, `MODE=recent`, R-074)가 만든 문서다. 계정: `admin`(9), `user`(1), `tester1`(**3, 그룹 관리자**), 비밀번호는 개발 계정과 같다.', '',
      '| 기능 | 요구사항 | 볼 문서 |\n|---|---|---|\n| 코드 강조·diff·복사 | R-070 | "묶음: 코드 강조", SR 변경 내역 |\n| 다크 모드 | R-071 | "묶음: 다크 모드" |\n| 표 붙여 넣기 | R-069 | "묶음: 표 붙여 넣기" |\n| 접기·이미지 크게 보기·태그 자동완성·임시 저장 | R-062~R-065 | 아래 기타 |\n| 위키 이동 | R-066 | "이동 시험 —" 문서, 공간 B·C |\n| 그룹 관리자 이동·그룹 권한 회수 | R-067·R-068 | 공간 D(그룹 공간) |', '',
      '## 코드 강조', pick(/^코드 강조|^묶음: 코드/), '## SR 변경 내역', pick(/^SR-|^묶음: SR/), '## 다크 모드', pick(/다크 모드/), '## 표 붙여 넣기', pick(/표 붙여 넣기/),
      '## 기타(R-062~R-065)', pick(/이미지 크게|접기 블록|태그 자동완성|임시 저장/), '## 위키 이동', pick(/^이동 |^관리자만/), '## 그룹 공간', pick(/^그룹 /)].join('\n') });
  console.log(`     최근 개선 위키 ${made.length}개`);
};
// 정리한 시험 데이터(R-079, organized.js)가 기능 시험 공간에 다시 쓰는 문서 묶음
module.exports.parts = { codeDocs, pasteDocs, zoomDoc, foldDoc, tagDoc, draftDoc, moveDoc };
