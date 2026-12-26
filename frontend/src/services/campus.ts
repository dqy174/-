import { API } from '@/config/api';
import { request } from '@/services/request';
import type {
  Activity,
  ActivityDetail,
  ActivityStatus,
  ActivityType,
  AdminRegistrationItem,
  CancelActivityResult,
  CancelResult,
  CheckInResult,
  CreateActivityPayload,
  CreateActivityResult,
  NotificationItem,
  PageResult,
  PublishActivityResult,
  RegistrationItem,
  RegistrationResult,
  RegistrationStatus,
} from '@/types/campus';

const toQuery = (params: Record<string, string | number | boolean | undefined>) =>
  Object.entries(params)
    .filter(([, value]) => value !== undefined)
    .map(([key, value]) => `${key}=${encodeURIComponent(String(value))}`)
    .join('&');

export const campusService = {
  getActivities(params: {
    pageNo?: number;
    pageSize?: number;
    activityType?: ActivityType;
    keyword?: string;
    status?: Extract<ActivityStatus, 'PUBLISHED' | 'FINISHED'> | 'PUBLISHED,FINISHED';
  }) {
    const query = toQuery(params);
    return request<PageResult<Activity>>({
      url: query ? `${API.activities}?${query}` : API.activities,
    });
  },

  getActivityDetail(activityId: number) {
    return request<ActivityDetail>({ url: API.activityDetail(activityId) });
  },

  getMyRegistrations(params: { pageNo?: number; pageSize?: number; status?: RegistrationStatus }) {
    const query = toQuery(params);
    return request<PageResult<RegistrationItem>>({
      url: query ? `${API.myRegistrations}?${query}` : API.myRegistrations,
    });
  },

  register(activityId: number) {
    return request<RegistrationResult>({ url: API.activityRegistrations(activityId), method: 'POST' });
  },

  cancelRegistration(registrationId: number) {
    return request<CancelResult>({ url: API.registrationCancel(registrationId), method: 'POST' });
  },

  getNotifications(params: { pageNo?: number; pageSize?: number; isRead?: boolean }) {
    const query = toQuery(params);
    return request<PageResult<NotificationItem>>({
      url: query ? `${API.myNotifications}?${query}` : API.myNotifications,
    });
  },

  getAdminActivities(params: { pageNo?: number; pageSize?: number; status?: ActivityStatus }) {
    const query = toQuery(params);
    return request<PageResult<Activity>>({
      url: query ? `${API.adminActivities}?${query}` : API.adminActivities,
    });
  },

  createActivity(payload: CreateActivityPayload) {
    return request<CreateActivityResult, CreateActivityPayload>({
      url: API.adminActivities,
      method: 'POST',
      data: payload,
    });
  },

  publishActivity(activityId: number) {
    return request<PublishActivityResult>({ url: API.adminPublishActivity(activityId), method: 'POST' });
  },

  cancelActivity(activityId: number, reason: string) {
    return request<CancelActivityResult, { reason: string }>({
      url: API.adminCancelActivity(activityId),
      method: 'POST',
      data: { reason },
    });
  },

  getAdminRegistrations(activityId: number, params: { pageNo?: number; pageSize?: number; status?: RegistrationStatus }) {
    const query = toQuery(params);
    const url = API.adminActivityRegistrations(activityId);
    return request<PageResult<AdminRegistrationItem>>({
      url: query ? `${url}?${query}` : url,
    });
  },

  checkIn(activityId: number, registrationId: number) {
    return request<CheckInResult>({
      url: API.adminCheckIn(activityId, registrationId),
      method: 'POST',
    });
  },
};
