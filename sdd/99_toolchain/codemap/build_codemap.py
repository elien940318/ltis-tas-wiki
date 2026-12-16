#!/usr/bin/env python3
"""코드 목록(sdd/01_planning/03_architecture/code-index.md)을 만든다 (71-code-map, R-072).

자바 클래스·패키지, MyBatis 매퍼, React 화면 파일마다 한 줄 설명을 모은다. 설명의 원본은 코드 안 주석이다.
  - 자바 클래스: 클래스 선언 바로 위 Javadoc의 첫 문장. 앞에 [옛 구조]·[지울 후보]를 붙이면 상태로 읽는다
  - 자바 패키지: package-info.java의 Javadoc 첫 문장
  - 매퍼 XML: 파일 안 첫 번째 <!-- --> 주석의 첫 줄
  - 화면 파일(.ts/.tsx, 테스트 제외): 첫 번째 주석(// 줄들 또는 /** */)의 첫 줄

사용:
  python3 sdd/99_toolchain/codemap/build_codemap.py          # 목록을 다시 만든다
  python3 sdd/99_toolchain/codemap/build_codemap.py --check  # 설명이 빠졌거나 목록이 낡았으면 실패(종료 코드 1)
"""
import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', '..'))
JAVA = os.path.join(ROOT, 'src', 'main', 'java')
BASE_PKG = 'com.ltis.taswiki'
MAPPERS = os.path.join(ROOT, 'src', 'main', 'resources', 'com', 'ltis', 'taswiki')  # R-092: 매퍼 XML은 인터페이스 옆(…/biz/dao/)
FRONT = os.path.join(ROOT, 'frontend', 'src')
OUT = os.path.join(ROOT, 'sdd', '01_planning', '03_architecture', 'code-index.md')
STATUSES = ('옛 구조', '지울 후보')

DECL = re.compile(r'^(?:public\s+|final\s+|abstract\s+)*(class|interface|enum|@interface)\s+(\w+)', re.M)


def read(path):
    with open(path, encoding='utf-8') as f:
        return f.read().replace('\r\n', '\n')


def clean(line):
    """주석 줄에서 기호를 빼고 첫 문장만. {@link X}·{@code X}는 X로"""
    line = re.sub(r'\{@(?:link|code)\s+([^}]+)\}', r'\1', line)
    line = re.sub(r'<[^>]+>', '', line).strip()
    return line.replace('|', '\\|')


ANNOTATION_TAIL = re.compile(r'@[\w.]+\s*(\((?:[^()]|\([^()]*\))*\))?\s*$', re.S)


def javadoc_before(text, pos):
    """pos(선언) 바로 위의 Javadoc(여러 줄 어노테이션도 건너뜀). 없으면 None"""
    head = text[:pos].rstrip()
    while True:
        m = ANNOTATION_TAIL.search(head)
        if not m or not re.match(r'^\s*$', head[:m.start()].split('\n')[-1]):
            break
        head = head[:m.start()].rstrip()
    lines = head.split('\n')
    if not lines or not lines[-1].rstrip().endswith('*/'):
        return None
    end = len(lines) - 1
    for i in range(end, -1, -1):
        if re.match(r'^\s*/\*\*', lines[i]):
            return '\n'.join(lines[i:end + 1])
        if i < end and re.search(r'\*/\s*$', lines[i]):
            return None  # 다른 주석의 끝을 먼저 만남(블록 주석 /* */ 등)
    return None


def first_sentence(lines):
    """첫 문단(빈 줄·태그·목록 전까지)을 이어 붙여 첫 문장까지. 너무 길면 자른다"""
    para = []
    for s in lines:
        if not s or s.startswith('@') or s.startswith('- ') or s.startswith('<'):
            if para:
                break
            continue
        para.append(s)
    text = ' '.join(para)
    cut = re.search(r'\.\s', text)
    if cut:
        text = text[:cut.start() + 1]
    if len(text) > 220:
        text = text[:219] + '…'
    return clean(text)


def first_doc_line(doc):
    if not doc:
        return ''
    lines = []
    for raw in doc.split('\n'):
        s = re.sub(r'^\s*/\*\*', '', raw)
        s = re.sub(r'\*/\s*$', '', s)
        lines.append(re.sub(r'^\s*\*', '', s).strip())
    return first_sentence(lines)


def split_status(desc):
    m = re.match(r'^\[(%s)\]\s*(.*)$' % '|'.join(STATUSES), desc)
    return (m.group(1), m.group(2)) if m else ('', desc)


def kind_of(text, name, decl_kind, pos):
    head = text[:pos]
    # 표준 계층(R-091, application-layering.md)은 이름 접미사가 곧 종류다
    for suffix in ('SVCImpl', 'SVC', 'BIZ', 'DEM', 'DQM'):
        if name.endswith(suffix):
            return suffix
    if decl_kind == 'interface':
        return '인터페이스'
    if decl_kind == 'enum':
        return '열거형'
    if decl_kind == '@interface':
        return '어노테이션'
    for ann, k in (('Controller', '컨트롤러'), ('RestController', '컨트롤러'), ('Configuration', '설정'),
                   ('Repository', 'DAO'), ('Service', '서비스'), ('Component', '부품')):
        if re.search(r'^@%s\b' % ann, head, re.M):
            return k
    if re.search(r'^@Table\b', head, re.M):
        return '엔티티'
    if re.search(r'(Vo|Form|Request)$', name):
        return '값'
    if name.endswith('Exception'):
        return '예외'
    return '기타'


def java_items():
    classes, packages, problems = [], {}, []
    for d, _, files in os.walk(JAVA):
        for f in sorted(files):
            if not f.endswith('.java'):
                continue
            path = os.path.join(d, f)
            rel = os.path.relpath(path, ROOT).replace('\\', '/')
            pkg = os.path.relpath(d, JAVA).replace(os.sep, '.')
            text = read(path)
            if f == 'package-info.java':
                m = re.search(r'^package\s', text, re.M)
                packages[pkg] = first_doc_line(javadoc_before(text, m.start())) if m else ''
                continue
            m = DECL.search(text)
            if not m:
                problems.append(f'{rel}: 클래스 선언을 찾지 못함')
                continue
            desc = first_doc_line(javadoc_before(text, m.start()))
            status, desc = split_status(desc)
            classes.append({'pkg': pkg, 'name': m.group(2), 'kind': kind_of(text, m.group(2), m.group(1), m.start()),
                            'desc': desc, 'status': status, 'path': rel})
            if not desc:
                problems.append(f'{rel}: 클래스 설명(선언 바로 위 Javadoc 첫 문장)이 없음')
    for pkg in sorted({c['pkg'] for c in classes}):
        if not packages.get(pkg):
            problems.append(f'{pkg}: 패키지 설명(package-info.java)이 없음')
    return classes, packages, problems


def comment_first_line(text, xml=False):
    if xml:
        m = re.search(r'<!--(.*?)-->', text, re.S)
        lines = m.group(1).split('\n') if m else []
    else:
        lines, inside, started = [], False, False
        for raw in text.split('\n')[:60]:
            s = raw.strip()
            if inside:
                lines.append(re.sub(r'\*/.*$', '', s).lstrip('*'))
                if '*/' in s:
                    break
            elif s.startswith('/*'):
                inside = True
                lines.append(re.sub(r'\*/.*$', '', s[2:]).lstrip('*'))
                if '*/' in s:
                    break
            elif s.startswith('//'):
                started = True
                lines.append(s[2:])
            elif started:
                break
    return first_sentence([s.strip() for s in lines if not s.strip().startswith('eslint')])


def mapper_items():
    items, problems = [], []
    paths = []
    for d, _, files in os.walk(MAPPERS):
        rel_dir = os.path.relpath(d, MAPPERS).replace('\\', '/')
        if not (rel_dir.endswith('biz/dao') or '/biz/dao/' in rel_dir + '/'):
            continue  # 매퍼가 아닌 설정 XML(메시지·보안)
        paths += [(rel_dir + '/' + f, os.path.join(d, f)) for f in files if f.endswith('.xml')]
    for rel, path in sorted(paths):
        desc = comment_first_line(read(path), xml=True)
        items.append({'name': rel, 'desc': desc})
        if not desc:
            problems.append(f'매퍼 {rel}: 첫 주석이 없음')
    return items, problems


def front_items():
    items, problems = [], []
    for d, _, files in os.walk(FRONT):
        for f in sorted(files):
            if not re.search(r'\.tsx?$', f) or re.search(r'\.test\.tsx?$', f) or f.endswith('.d.ts'):
                continue
            path = os.path.join(d, f)
            rel = os.path.relpath(path, FRONT).replace('\\', '/')
            if rel.startswith('test/'):
                continue
            desc = comment_first_line(read(path))
            items.append({'name': rel, 'desc': desc})
            if not desc:
                problems.append(f'화면 frontend/src/{rel}: 첫 주석이 없음')
    return sorted(items, key=lambda x: x['name']), problems


def render(classes, packages, mappers, fronts):
    out = []
    w = out.append
    w('# 코드 목록 (자동 생성)')
    w('')
    w('> 이 파일은 `sdd/99_toolchain/codemap/build_codemap.py`가 만든다. 직접 고치지 않는다. 설명을 바꾸려면 코드 안 주석을 고친다(규칙은 그 스크립트와 README).')
    w('> 기능별로 어느 파일을 보는지는 `code-map.md`(기능 지도)를 본다.')
    w('')
    by_status = {s: sum(1 for c in classes if c['status'] == s) for s in STATUSES}
    w(f'- 자바 클래스 {len(classes)}개(패키지 {len({c["pkg"] for c in classes})}개), 매퍼 {len(mappers)}개, 화면 파일 {len(fronts)}개')
    w(f'- 상태: `옛 구조` {by_status["옛 구조"]}개(원본에서 온 방식. 새 코드의 본보기로 삼지 않는다), `지울 후보` {by_status["지울 후보"]}개(쓰는 곳이 없다. 지우는 것은 따로 작업한다)')
    w('')
    w('## 자바')
    for pkg in sorted({c['pkg'] for c in classes}):
        short = pkg[len(BASE_PKG) + 1:] if pkg.startswith(BASE_PKG + '.') else ('(루트)' if pkg == BASE_PKG else pkg)
        w('')
        w(f'### {short}')
        w('')
        w(packages.get(pkg) or '(패키지 설명 없음)')
        w('')
        w('| 클래스 | 종류 | 설명 | 상태 |')
        w('|---|---|---|---|')
        for c in sorted((c for c in classes if c['pkg'] == pkg), key=lambda c: c['name']):
            w(f'| `{c["name"]}` | {c["kind"]} | {c["desc"] or "(설명 없음)"} | {c["status"]} |')
    w('')
    w('## MyBatis 매퍼 (`src/main/resources/com/ltis/taswiki` 아래 `…/biz/dao/*.xml`, 인터페이스와 같은 경로)')
    w('')
    w('| 파일 | 설명 |')
    w('|---|---|')
    for m in mappers:
        w(f'| `{m["name"]}` | {m["desc"] or "(설명 없음)"} |')
    w('')
    w('## 화면 (`frontend/src`, 테스트 제외)')
    w('')
    w('| 파일 | 설명 |')
    w('|---|---|')
    for fr in fronts:
        w(f'| `{fr["name"]}` | {fr["desc"] or "(설명 없음)"} |')
    w('')
    return '\n'.join(out)


def main():
    check = '--check' in sys.argv
    classes, packages, p1 = java_items()
    mappers, p2 = mapper_items()
    fronts, p3 = front_items()
    problems = p1 + p2 + p3
    text = render(classes, packages, mappers, fronts)
    if check:
        current = read(OUT) if os.path.exists(OUT) else ''
        if current != text:
            problems.append('code-index.md가 코드와 다르다(스크립트를 --check 없이 돌려 다시 만든다)')
        for p in problems:
            print('!! ' + p)
        print(f'클래스 {len(classes)}, 매퍼 {len(mappers)}, 화면 {len(fronts)}, 문제 {len(problems)}')
        if problems:
            sys.exit(1)
        print('OK')
        return
    with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
        f.write(text)
    print(f'다시 만듦: {os.path.relpath(OUT, ROOT)}')
    print(f'클래스 {len(classes)}, 매퍼 {len(mappers)}, 화면 {len(fronts)}, 설명 없음 {len(problems)}')


if __name__ == '__main__':
    main()
