export const API_BASE_URL = 'http://192.168.1.21:8080';

/**
 * 本地联调备用开关：默认关闭。
 * 仅在后端尚未启动时手动打开，不会请求任何虚构接口。
 */
export const ENABLE_MOCK = false;

export const API = {
  activities: '/api/v1/activities',
  activityDetail: (activityId: number) => `/api/v1/activities/${activityId}`,
  activityRegistrations: (activityId: number) => `/api/v1/activities/${activityId}/registrations`,
  myRegistrations: '/api/v1/me/registrations',
  registrationCancel: (registrationId: number) => `/api/v1/registrations/${registrationId}/cancel`,
  myNotifications: '/api/v1/me/notifications',
  adminActivities: '/api/v1/admin/activities',
  adminPublishActivity: (activityId: number) => `/api/v1/admin/activities/${activityId}/publish`,
  adminCancelActivity: (activityId: number) => `/api/v1/admin/activities/${activityId}/cancel`,
  adminActivityRegistrations: (activityId: number) => `/api/v1/admin/activities/${activityId}/registrations`,
  adminCheckIn: (activityId: number, registrationId: number) =>
    `/api/v1/admin/activities/${activityId}/registrations/${registrationId}/check-in`,
} as const;
