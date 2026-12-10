// 위키 문서 (R-016 8단계, 31). 규칙: sdd/01_planning/05_api/api-conventions.md
import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { api } from './client';
import { useCommentActions, useCommentList } from './comments';

export interface Heading {
  level: number;
  text: string;
  id: string;
}

export type WikiFormat = 'MARKDOWN' | 'GLIDER';

export interface Wiki {
  wikiIdx: number;
  spaceIdx: number;
  spaceName: string | null;
  title: string;
  format: WikiFormat;
  revision: number;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  updatedAt: string | null;
  viewCount: number;
  agreeCount: number;
  canEdit: boolean;
  /** 삭제 버튼: 공간 수정 권한 + (등급 3·8·9 또는 처음 쓴 사람), R-051 */
  canDelete: boolean;
  /** 하위 글 수(삭제·이동 창 안내) */
  childCount: number;
  /** 이동 버튼: 공간 수정 권한 + (처음 쓴 사람 또는 등급 9), R-066 */
  canMove: boolean;
  tags: string[];
  /** 원문. HTML로 넣지 않는다(글자로만 다룬다) */
  markdown?: string;
  /** 옛 형식(GLIDER) 문서의 원문(47). 글자로만 보여 주고, 수정하면 마크다운 편집기에 넣는다 */
  source?: string;
  /** 서버가 새니타이즈한 HTML. 화면에 넣어도 되는 유일한 HTML(MarkdownView) */
  html?: string;
  headings?: Heading[];
  mermaidCount?: number;
}

export interface Rendered {
  html: string;
  headings: Heading[];
  mermaidCount: number;
}

export interface WikiInput {
  title: string;
  markdown: string;
  tags: string[];
  editReason?: string;
  baseRevision?: number;
  /** 하위 글이면 부모 위키(32) */
  parentIdx?: number;
  /** 본문에 넣은 임시 첨부의 저장 이름(32). 저장하면 이 위키에 붙는다 */
  uploads?: string[];
}

/** 올린 파일(32). url은 /api/files/{saveName} 하나라 저장 전·뒤에 같다 */
export interface Uploaded {
  name: string;
  saveName: string;
  size: number;
  image: boolean;
  url: string;
}

export interface WikiFile {
  fileIdx: number;
  name: string;
  saveName: string;
  type: string | null;
  size: number | null;
  image: boolean;
  url: string;
}

export interface TemplateSummary {
  templateIdx: number;
  name: string;
  authorIdx: number | null;
  authorNick: string | null;
  createdAt: string | null;
  canDelete: boolean;
  /** 고칠 수 있는지(작성자·관리자, 81) */
  canEdit: boolean;
}

export interface TemplateDetail {
  templateIdx: number;
  name: string;
  markdown: string;
  authorIdx: number | null;
  /** 고치기·지우기 권한(작성자·관리자, 81) */
  canEdit: boolean;
  canDelete: boolean;
}

export interface Revision {
  revision: number;
  title: string;
  format: WikiFormat;
  editorIdx: number | null;
  editorNick: string | null;
  savedAt: string | null;
  reason: string | null;
  current: boolean;
}

export interface RevisionDetail {
  wikiIdx: number;
  revision: number;
  title: string;
  format: WikiFormat;
  /** 원문. 글자로만 다룬다 */
  markdown?: string;
  /** 서버가 새니타이즈한 HTML(MarkdownView에만) */
  html?: string;
}

export type { Comment } from './comments';

export const wikiKeys = {
  wiki: (idx: number) => ['wiki', idx] as const,
  comments: (idx: number) => ['wiki', idx, 'comments'] as const,
  render: (markdown: string) => ['markdown-render', markdown] as const,
  files: (idx: number) => ['wiki', idx, 'files'] as const,
  revisions: (idx: number) => ['wiki', idx, 'revisions'] as const,
  revision: (idx: number, rev: number) => ['wiki', idx, 'revisions', rev] as const,
  templates: ['markdown-templates'] as const,
};

/** 임시 첨부 올리기(32). 위키를 저장할 때 uploads에 saveName을 넣는다 */
export function uploadFile(file: File) {
  const form = new FormData();
  form.append('file', file);
  return api.upload<Uploaded>('/api/uploads', form);
}

export function useWikiFiles(wikiIdx: number) {
  return useQuery({ queryKey: wikiKeys.files(wikiIdx), queryFn: () => api.get<WikiFile[]>(`/api/wikis/${wikiIdx}/files`) });
}

export function deleteWikiFile(wikiIdx: number, fileIdx: number) {
  return api.del<{ fileIdx: number }>(`/api/wikis/${wikiIdx}/files/${fileIdx}`);
}

export function useTemplates(enabled = true) {
  return useQuery({
    queryKey: wikiKeys.templates,
    queryFn: () => api.get<TemplateSummary[]>('/api/markdown/templates'),
    enabled,
  });
}

export function getTemplate(templateIdx: number) {
  return api.get<TemplateDetail>(`/api/markdown/templates/${templateIdx}`);
}

/** 템플릿 보기 화면(34) */
export function useTemplate(templateIdx: number) {
  return useQuery({ queryKey: [...wikiKeys.templates, templateIdx], queryFn: () => getTemplate(templateIdx) });
}

export function createTemplate(name: string, markdown: string) {
  return api.post<{ templateIdx: number }>('/api/markdown/templates', { name, markdown });
}

/** 이름·원문 고치기(81, R-082) */
export function updateTemplate(templateIdx: number, name: string, markdown: string) {
  return api.put<{ templateIdx: number }>(`/api/markdown/templates/${templateIdx}`, { name, markdown });
}

export function deleteTemplate(templateIdx: number) {
  return api.del<null>(`/api/markdown/templates/${templateIdx}`);
}

export function useRevisions(wikiIdx: number) {
  return useQuery({ queryKey: wikiKeys.revisions(wikiIdx), queryFn: () => api.get<Revision[]>(`/api/wikis/${wikiIdx}/revisions`) });
}

export function useRevision(wikiIdx: number, revision: number | null) {
  return useQuery({
    queryKey: wikiKeys.revision(wikiIdx, revision ?? 0),
    queryFn: () => api.get<RevisionDetail>(`/api/wikis/${wikiIdx}/revisions/${revision}`),
    enabled: revision !== null,
    staleTime: Infinity,
  });
}

/** 그 리비전의 제목·원문으로 새 리비전. baseRevision이 지금과 다르면 409 */
export function restoreRevision(wikiIdx: number, revision: number, baseRevision: number) {
  return api.post<{ wikiIdx: number; revision: number }>(`/api/wikis/${wikiIdx}/revisions/${revision}/restore`, {
    baseRevision,
  });
}

export function useWiki(wikiIdx: number) {
  return useQuery({ queryKey: wikiKeys.wiki(wikiIdx), queryFn: () => api.get<Wiki>(`/api/wikis/${wikiIdx}`) });
}

/** 미리보기(입력이 멈춘 뒤의 원문을 넘긴다). 새 결과가 올 때까지 이전 결과를 보여 준다 */
/** enabled가 false면 요청하지 않는다(편집기의 "편집만" 보기, 58) */
export function useRenderPreview(markdown: string, enabled = true) {
  return useQuery({
    queryKey: wikiKeys.render(markdown),
    queryFn: () => api.post<Rendered>('/api/markdown/render', { markdown }),
    placeholderData: keepPreviousData,
    staleTime: Infinity,
    enabled,
  });
}

export function createWiki(spaceIdx: number, input: WikiInput) {
  return api.post<{ wikiIdx: number; revision: number }>(`/api/spaces/${spaceIdx}/wikis`, input);
}

export function updateWiki(wikiIdx: number, input: WikiInput) {
  return api.put<{ wikiIdx: number; revision: number }>(`/api/wikis/${wikiIdx}`, input);
}

export function recordView(wikiIdx: number) {
  return api.post<null>(`/api/wikis/${wikiIdx}/views`);
}

/** 공감. 공감 수(성공), -1 이미 공감, -2 오류, -3 본인 글 */
export function agreeWiki(wikiIdx: number) {
  return api.post<number>(`/api/wikis/${wikiIdx}/agree`);
}

export function favoriteWiki(wikiIdx: number) {
  return api.post<{ added: boolean }>(`/api/wikis/${wikiIdx}/favorite`);
}

export function reportWiki(wikiIdx: number) {
  return api.post<{ message: string }>(`/api/wikis/${wikiIdx}/report`);
}

export function addFriend(targetUserIdx: number) {
  return api.post<{ message: string }>('/api/friends', { targetUserIdx });
}

export function deleteWiki(wikiIdx: number, revision: number) {
  return api.del<{ flag?: string; msg?: string }>(`/api/wikis/${wikiIdx}?revision=${revision}`);
}

// ===== 위키 이동 (R-066, 65). 처음 쓴 사람·등급 9 + 원래·옮길 공간 수정 권한(서버가 검사) =====
export interface MoveSpace {
  spaceIdx: number;
  name: string;
  current: boolean;
}

/** 부모 후보(트리 순서). level은 트리에서의 깊이(맨 위 0) */
export interface MoveParent {
  wikiIdx: number;
  title: string;
  level: number;
}

export interface MoveResult {
  wikiIdx: number;
  spaceIdx: number;
  parentIdx: number | null;
  moved: number;
}

export function useMoveSpaces(wikiIdx: number, enabled: boolean) {
  return useQuery({
    queryKey: ['wiki', wikiIdx, 'move', 'spaces'],
    queryFn: () => api.get<MoveSpace[]>(`/api/wikis/${wikiIdx}/move/spaces`),
    enabled,
  });
}

export function useMoveParents(wikiIdx: number, spaceIdx: number | null) {
  return useQuery({
    queryKey: ['wiki', wikiIdx, 'move', 'parents', spaceIdx],
    queryFn: () => api.get<MoveParent[]>(`/api/wikis/${wikiIdx}/move/parents?spaceIdx=${spaceIdx}`),
    enabled: spaceIdx !== null,
  });
}

/** parentIdx가 null이면 그 공간의 맨 위 */
export function moveWiki(wikiIdx: number, spaceIdx: number, parentIdx: number | null) {
  return api.post<MoveResult>(`/api/wikis/${wikiIdx}/move`, { spaceIdx, parentIdx });
}

export function useComments(wikiIdx: number) {
  return useCommentList(`/api/wikis/${wikiIdx}`, wikiKeys.comments(wikiIdx));
}

export function useCommentMutations(wikiIdx: number) {
  return useCommentActions(`/api/wikis/${wikiIdx}`, wikiKeys.comments(wikiIdx));
}
