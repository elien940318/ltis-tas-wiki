// 관리자 회원·그룹 API (45-admin-member-screens). 관리자(등급 9)만 부를 수 있다(서버가 403)
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';

export interface AdminUser {
  userIdx: number;
  userId: string;
  nick: string;
  name: string | null;
  grade: number;
  point: number | null;
  techYn: string | null;
  /** Y 승인, N 승인 대기 */
  authYn: string | null;
  /** Y 탈퇴 */
  away: string;
  joinedAt: string | null;
  visitedAt: string | null;
}

export interface AdminUserDetail extends AdminUser {
  email: string | null;
  groups: { groupIdx: number; name: string }[];
}

export interface AdminGroup {
  groupIdx: number;
  name: string;
  /** 0 조직, 1 사용자 생성 그룹 */
  type: string | null;
  info: string | null;
  ownerIdx: number | null;
  ownerNick: string | null;
  /** 1이면 기본 그룹(지울 수 없음) */
  required: number;
  memberCount: number;
  createdAt: string | null;
}

export interface GroupMember {
  userIdx: number;
  userId: string;
  nick: string;
  name: string | null;
  addedAt: string | null;
}

export interface Manager {
  userIdx: number;
  userId: string;
  nick: string;
  name: string | null;
}

/** 서버 AdminMemberService.GRADES와 같다 */
export const GRADE_LABELS: Record<string, string> = {
  '1': '일반사용자',
  '3': '그룹관리자',
  '8': '사이트운영자',
  '9': '시스템어드민',
};

export const gradeLabel = (g: number | null) => (g != null && GRADE_LABELS[String(g)]) || String(g ?? '');

export const GROUP_TYPE_LABELS: Record<string, string> = { '0': '조직', '1': '사용자 생성 그룹' };

export const GROUP_NAME_MAX = 50;
export const GROUP_INFO_MAX = 400;

export interface UserFilter {
  q?: string;
  grade?: string;
  groupIdx?: string;
  /** all(기본)·pending·away */
  status?: string;
}

const keys = {
  all: ['admin-members'] as const,
  users: (filter: UserFilter) => ['admin-members', 'users', filter] as const,
  user: (idx: number) => ['admin-members', 'user', idx] as const,
  groups: ['admin-members', 'groups'] as const,
  managers: ['admin-members', 'managers'] as const,
  groupUsers: (idx: number) => ['admin-members', 'group-users', idx] as const,
};

function query(params: Record<string, string | undefined>) {
  const q = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) if (v != null && v.trim() !== '') q.set(k, v.trim());
  const s = q.toString();
  return s ? `?${s}` : '';
}

export function useAdminUsers(filter: UserFilter) {
  return useQuery({
    queryKey: keys.users(filter),
    queryFn: () => api.get<AdminUser[]>(`/api/admin/users${query({ ...filter })}`),
    placeholderData: keepPreviousData,
  });
}

export function useAdminUser(userIdx: number | null) {
  return useQuery({
    queryKey: keys.user(userIdx ?? 0),
    queryFn: () => api.get<AdminUserDetail>(`/api/admin/users/${userIdx}`),
    enabled: userIdx != null,
  });
}

export function useAdminGroups() {
  return useQuery({ queryKey: keys.groups, queryFn: () => api.get<AdminGroup[]>('/api/admin/groups') });
}

export function useManagers(enabled = true) {
  return useQuery({ queryKey: keys.managers, queryFn: () => api.get<Manager[]>('/api/admin/groups/managers'), enabled });
}

export function useGroupUsers(groupIdx: number | null) {
  return useQuery({
    queryKey: keys.groupUsers(groupIdx ?? 0),
    queryFn: () => api.get<GroupMember[]>(`/api/admin/groups/${groupIdx}/users`),
    enabled: groupIdx != null,
  });
}

/** 바꾸면 회원·그룹 조회를 모두 다시 읽는다(첫 화면의 수도) */
function useMemberMutation<T, R = unknown>(fn: (input: T) => Promise<R>, skip?: (input: T) => (key: readonly unknown[]) => boolean) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: fn,
    onSuccess: (_data, input) => {
      const s = skip?.(input);
      client.invalidateQueries({ queryKey: keys.all, predicate: s ? (q) => !s(q.queryKey) : undefined });
      client.invalidateQueries({ queryKey: ['admin', 'overview'] });
    },
  });
}

export interface ProfileInput {
  grade: number;
  techYn: string;
  point: number;
}

export function useUpdateUser(userIdx: number) {
  return useMemberMutation((input: ProfileInput) => api.put(`/api/admin/users/${userIdx}`, input));
}

export function useApproveUser() {
  return useMemberMutation((userIdx: number) => api.post(`/api/admin/users/${userIdx}/approve`));
}

/** 임시 비밀번호는 응답으로 한 번만 받는다(다시 읽지 않음) */
export function useResetPassword() {
  return useMutation({
    mutationFn: (userIdx: number) => api.post<{ tempPassword: string }>(`/api/admin/users/${userIdx}/password-reset`),
  });
}

export interface GroupInput {
  name: string;
  type: string;
  info: string;
  ownerIdx: number | null;
}

export function useCreateGroup() {
  return useMemberMutation((input: GroupInput) => api.post<{ groupIdx: number }>('/api/admin/groups', input));
}

export function useUpdateGroup(groupIdx: number) {
  return useMemberMutation((input: GroupInput) => api.put(`/api/admin/groups/${groupIdx}`, input));
}

/** 지운 그룹의 회원 목록은 다시 읽지 않는다(404) */
export function useDeleteGroup() {
  return useMemberMutation(
    (groupIdx: number) => api.del(`/api/admin/groups/${groupIdx}`),
    (groupIdx) => (key) => key[1] === 'group-users' && key[2] === groupIdx,
  );
}

export function useAddGroupUsers(groupIdx: number) {
  return useMemberMutation((userIdxs: number[]) => api.post<{ added: number }>(`/api/admin/groups/${groupIdx}/users`, { userIdxs }));
}

export function useRemoveGroupUsers(groupIdx: number) {
  return useMemberMutation((userIdxs: number[]) => api.del(`/api/admin/groups/${groupIdx}/users?userIdxs=${userIdxs.join(',')}`));
}
