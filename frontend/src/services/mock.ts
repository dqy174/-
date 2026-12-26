import dayjs from 'dayjs';
import type { ApiResponse } from '@/types/campus';

interface MockOptions<T> {
  url: string;
  method: 'GET' | 'POST';
  data?: T;
}

/**
 * 仅供本地页面预览的最小 Mock。开关在 config/api.ts，默认关闭。
 * 返回形状严格复用接口文档中的字段，不新增前端专属接口。
 */
export async function mockRequest<T>(options: MockOptions<unknown>): Promise<ApiResponse<T>> {
  const now = dayjs().format('YYYY-MM-DD HH:mm:ss');
  const path = options.url.split('?')[0];
  const activity = {
    id: 1,
    title: '校园成长主题讲座',
    activityType: 'LECTURE',
    location: '教学楼 A201',
    startTime: dayjs().add(7, 'day').hour(14).minute(0).second(0).format('YYYY-MM-DD HH:mm:ss'),
    endTime: dayjs().add(7, 'day').hour(16).minute(0).second(0).format('YYYY-MM-DD HH:mm:ss'),
    signupStartTime: dayjs().subtract(1, 'day').format('YYYY-MM-DD HH:mm:ss'),
    signupEndTime: dayjs().add(5, 'day').format('YYYY-MM-DD HH:mm:ss'),
    capacity: 30,
    signedUpCount: 28,
    waitlistCount: 0,
    description: '用于本地页面预览的模拟活动内容。',
    status: 'PUBLISHED',
  };

  let data: unknown = null;
  if (path === '/api/v1/activities') {
    data = { items: [activity], pageNo: 1, pageSize: 10, total: 1, totalPages: 1 };
  } else if (path === '/api/v1/activities/1') {
    data = { ...activity, myRegistration: null };
  } else if (path === '/api/v1/me/registrations') {
    data = { items: [], pageNo: 1, pageSize: 10, total: 0, totalPages: 0 };
  } else if (path === '/api/v1/me/notifications') {
    data = { items: [], pageNo: 1, pageSize: 20, total: 0, totalPages: 0 };
  } else if (path.endsWith('/registrations') && options.method === 'POST') {
    data = { registrationId: 1, activityId: 1, status: 'SIGNED_UP', waitlistNo: null, signedUpAt: now };
  } else if (path.endsWith('/cancel') && options.method === 'POST' && !path.includes('/admin/activities/')) {
    data = { registrationId: 1, status: 'CANCELED', promotedRegistrationId: null };
  } else if (path === '/api/v1/admin/activities' && options.method === 'POST') {
    data = { id: 2, status: 'DRAFT' };
  } else if (path.endsWith('/publish')) {
    data = { id: 1, status: 'PUBLISHED', publishedAt: now };
  } else if (path.endsWith('/cancel')) {
    data = { id: 1, status: 'CANCELED', canceledAt: now, notifiedCount: 0 };
  } else if (path.includes('/admin/activities/') && path.endsWith('/registrations')) {
    data = { items: [], pageNo: 1, pageSize: 20, total: 0, totalPages: 0 };
  } else if (path.endsWith('/check-in')) {
    data = { registrationId: 1, status: 'CHECKED_IN', checkedInAt: now };
  }

  return { code: 200, message: '操作成功', data: data as T };
}
