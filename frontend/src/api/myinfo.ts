// 내 정보 API (40-my-info-screens). 회원 번호는 보내지 않는다(서버가 세션으로 정한다).
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { api } from './client';
import { meKeys } from './me';

export interface Profile {
  userIdx: number;
  userId: string;
  name: string;
  nick: string;
  site: string;
  photoUrl: string | null;
}

export interface ProfileInput {
  name: string;
  nick: string;
  site: string;
}

export type JoinStatus = 'APPROVE' | 'REQUEST' | 'CANCEL' | 'REJECT' | 'REAPPLICATION';

export interface MyJoin {
  joinIdx: number;
  spaceIdx: number;
  spaceName: string;
  status: JoinStatus;
  createdAt: string | null;
  inviterNick?: string | null;
}

export interface Friend {
  userIdx: number;
  nick: string;
  addedAt: string | null;
  mutual?: boolean;
}

/** 서버 MyInfoService와 같다 */
export const NAME_MAX = 30;
export const NICK_MAX = 30;
export const SITE_MAX = 100;

/** 내가 관리하는 그룹(82, R-083) */
export interface MyGroup {
  groupIdx: number;
  name: string;
  info: string | null;
  memberCount: number;
}

/** 내 그룹의 회원. manager: 그룹 관리자(뺄 수 없음) */
export interface MyGroupMember {
  userIdx: number;
  nick: string;
  name: string | null;
  addedAt: string | null;
  manager: boolean;
}

export const myKeys = {
  profile: ['my', 'profile'] as const,
  joins: ['my', 'space-joins'] as const,
  friends: ['my', 'friends'] as const,
  groups: ['my', 'groups'] as const,
  groupMembers: (groupIdx: number) => ['my', 'groups', groupIdx, 'users'] as const,
};

export function useProfile() {
  return useQuery({ queryKey: myKeys.profile, queryFn: () => api.get<Profile>('/api/me/profile') });
}

/** 프로필·사진을 바꾸면 헤더 닉네임(/api/me)도 다시 읽는다 */
function useRefreshProfile() {
  const queryClient = useQueryClient();
  return () => {
    void queryClient.invalidateQueries({ queryKey: myKeys.profile });
    void queryClient.invalidateQueries({ queryKey: meKeys.me });
  };
}

export function useSaveProfile() {
  const refresh = useRefreshProfile();
  return useMutation({ mutationFn: (input: ProfileInput) => api.put<{ message: string }>('/api/me/profile', input), onSuccess: refresh });
}

export function useUploadPhoto() {
  const refresh = useRefreshProfile();
  return useMutation({
    mutationFn: (file: File) => {
      const form = new FormData();
      form.append('file', file);
      return api.upload<{ photoUrl: string }>('/api/me/photo', form);
    },
    onSuccess: refresh,
  });
}

export function useDeletePhoto() {
  const refresh = useRefreshProfile();
  return useMutation({ mutationFn: () => api.del<{ message: string }>('/api/me/photo'), onSuccess: refresh });
}

export function changePassword(currentPassword: string, newPassword: string) {
  return api.post<{ message: string }>('/api/me/password', { currentPassword, newPassword });
}

export function leave(password: string) {
  return api.post<{ message: string }>('/api/me/away', { password });
}

export function useMyJoins() {
  return useQuery({ queryKey: myKeys.joins, queryFn: () => api.get<{ requests: MyJoin[]; invites: MyJoin[] }>('/api/me/space-joins') });
}

/** 신청 취소(CANCEL), 초대 수락(APPROVE)·거절(REJECT). 기존 API(36): 공간은 서버가 기록에서 찾는다 */
export function useDecideJoin() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ join, status }: { join: MyJoin; status: 'CANCEL' | 'APPROVE' | 'REJECT' }) =>
      api.put<{ rtnResult: number; rtnMsg?: string }>(`/api/space-joins/${join.joinIdx}`, { spaceIdx: join.spaceIdx, status }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: myKeys.joins });
      void queryClient.invalidateQueries({ queryKey: ['spaces'] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
    },
  });
}

export function useFriends() {
  return useQuery({ queryKey: myKeys.friends, queryFn: () => api.get<{ mine: Friend[]; toMe: Friend[] }>('/api/me/friends') });
}

export function useFriendActions() {
  const queryClient = useQueryClient();
  const refresh = () => queryClient.invalidateQueries({ queryKey: myKeys.friends });
  return {
    add: useMutation({
      mutationFn: (targetUserIdx: number) => api.post<{ message: string }>('/api/friends', { targetUserIdx }),
      onSuccess: refresh,
    }),
    remove: useMutation({ mutationFn: (targetUserIdx: number) => api.del<number>(`/api/friends/${targetUserIdx}`), onSuccess: refresh }),
  };
}

/** 내 그룹(82, R-083): 그룹 관리자가 자기 그룹 회원을 보고 넣고 뺀다. 서버가 그룹 관리자 본인인지 다시 검사한다 */
export function useMyGroups() {
  return useQuery({ queryKey: myKeys.groups, queryFn: () => api.get<MyGroup[]>('/api/me/groups') });
}

export function useMyGroupMembers(groupIdx: number | null) {
  return useQuery({
    queryKey: myKeys.groupMembers(groupIdx ?? 0),
    queryFn: () => api.get<MyGroupMember[]>(`/api/me/groups/${groupIdx}/users`),
    enabled: groupIdx != null,
  });
}

export function useMyGroupMemberActions(groupIdx: number) {
  const queryClient = useQueryClient();
  // 회원 수가 목록에도 나오므로 그룹 목록까지 다시 읽는다. 공간 권한도 바뀌니 공간 목록·대시보드도
  const refresh = () => {
    void queryClient.invalidateQueries({ queryKey: myKeys.groups });
    void queryClient.invalidateQueries({ queryKey: ['spaces'] });
    void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
  };
  return {
    add: useMutation({
      mutationFn: (userIdxs: number[]) => api.post<{ added: number }>(`/api/me/groups/${groupIdx}/users`, { userIdxs }),
      onSuccess: refresh,
    }),
    remove: useMutation({
      mutationFn: (userIdxs: number[]) => api.del<{ message: string }>(`/api/me/groups/${groupIdx}/users?userIdxs=${userIdxs.join(',')}`),
      onSuccess: refresh,
    }),
  };
}
