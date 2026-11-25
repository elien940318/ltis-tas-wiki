// 공간 관리 API (36-space-manage-screens): 만들기·설정·로고, 고를 수 있는 그룹·회원, 가입 관리·초대.
// 권한은 서버가 검사한다(만들기 등급 3, 나머지 공간 관리 권한).
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import type { Privacy } from './spaces';

export interface GroupOption {
  groupIdx: number;
  name: string;
}

export interface UserOption {
  userIdx: number;
  nick: string;
  name: string | null;
}

export interface SpaceFormValues {
  name: string;
  description: string;
  exposed: boolean;
  viewPrivacy: Privacy;
  editPrivacy: Privacy;
  viewGroups: number[];
  viewUsers: number[];
  editGroups: number[];
  editUsers: number[];
}

export interface SpaceSettings {
  spaceIdx: number;
  name: string;
  description: string | null;
  exposed: boolean;
  viewPrivacy: Privacy;
  editPrivacy: Privacy;
  adminIdx: number;
  adminNick: string | null;
  viewGroups: GroupOption[];
  viewUsers: UserOption[];
  editGroups: GroupOption[];
  editUsers: UserOption[];
  logoUrl: string | null;
}

export interface JoinRequestItem {
  joinIdx: number;
  userIdx: number;
  nick: string | null;
  requestedAt: string;
}

export interface InviteItem {
  joinIdx: number;
  userIdx: number;
  nick: string | null;
  invitedAt: string;
  status: 'REQUEST' | 'APPROVE' | 'REJECT' | 'CANCEL' | 'REAPPLICATION';
}

export interface Joins {
  requests: JoinRequestItem[];
  invites: InviteItem[];
}

/** 공간을 만들 수 있는 최소 등급(서버 SpaceSettingsApiController.CREATE_GRADE) */
export const CREATE_GRADE = 3;

export const settingsKeys = {
  settings: (spaceIdx: number) => ['spaces', spaceIdx, 'settings'] as const,
  joins: (spaceIdx: number) => ['spaces', spaceIdx, 'joins'] as const,
  groups: ['space-members', 'groups'] as const,
  users: (q: string) => ['space-members', 'users', q] as const,
};

export function useSpaceSettings(spaceIdx: number) {
  return useQuery({ queryKey: settingsKeys.settings(spaceIdx), queryFn: () => api.get<SpaceSettings>(`/api/spaces/${spaceIdx}/settings`) });
}

export function useGroupOptions() {
  return useQuery({ queryKey: settingsKeys.groups, queryFn: () => api.get<GroupOption[]>('/api/space-members/groups') });
}

/** 검색어가 비면 부르지 않는다 */
export function useUserSearch(q: string) {
  return useQuery({
    queryKey: settingsKeys.users(q),
    queryFn: () => api.get<UserOption[]>(`/api/space-members/users?q=${encodeURIComponent(q)}`),
    enabled: q.length > 0,
  });
}

export function useCreateSpace() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (values: SpaceFormValues) => api.post<{ spaceIdx: number }>('/api/spaces', values),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['spaces'] }),
  });
}

export function useUpdateSpace(spaceIdx: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (values: SpaceFormValues) => api.put<{ message: string }>(`/api/spaces/${spaceIdx}`, values),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['spaces'] }),
  });
}

export function useUploadLogo(spaceIdx: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (file: File) => {
      const form = new FormData();
      form.append('file', file);
      return api.upload<{ logoUrl: string }>(`/api/spaces/${spaceIdx}/logo`, form);
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['spaces', spaceIdx] }),
  });
}

export function useDeleteLogo(spaceIdx: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => api.del<{ message: string }>(`/api/spaces/${spaceIdx}/logo`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['spaces', spaceIdx] }),
  });
}

export function useJoins(spaceIdx: number) {
  return useQuery({ queryKey: settingsKeys.joins(spaceIdx), queryFn: () => api.get<Joins>(`/api/spaces/${spaceIdx}/joins`) });
}

export function useDecideJoin(spaceIdx: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ joinIdx, action }: { joinIdx: number; action: 'approve' | 'reject' }) =>
      api.put<{ message: string }>(`/api/spaces/${spaceIdx}/joins/${joinIdx}`, { action }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['spaces', spaceIdx] }),
  });
}

export function useInvite(spaceIdx: number) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (userIdxs: number[]) => api.post<{ invited: number[]; skipped: number[] }>(`/api/spaces/${spaceIdx}/invites`, { userIdxs }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: settingsKeys.joins(spaceIdx) }),
  });
}
