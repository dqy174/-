import dayjs from 'dayjs';
import type { ActivityStatus, ActivityType, RegistrationStatus } from '@/types/campus';

export const ACTIVITY_TYPE_LABEL: Record<ActivityType, string> = {
  LECTURE: '讲座',
  TRAINING: '培训',
  VOLUNTEER: '志愿活动',
  CLUB: '社团活动',
};

export const ACTIVITY_STATUS_LABEL: Record<ActivityStatus, string> = {
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  CANCELED: '已取消',
  FINISHED: '已结束',
};

export const REGISTRATION_STATUS_LABEL: Record<RegistrationStatus, string> = {
  SIGNED_UP: '报名成功',
  WAITLISTED: '候补中',
  CANCELED: '已取消',
  CHECKED_IN: '已签到',
};

export function formatTime(value?: string | null): string {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-';
}

export function getRemainingCapacity(capacity: number, signedUpCount: number): number {
  return Math.max(capacity - signedUpCount, 0);
}

export function isCancellationClosed(startTime: string): boolean {
  return dayjs().isAfter(dayjs(startTime).subtract(24, 'hour')) || dayjs().isSame(dayjs(startTime).subtract(24, 'hour'));
}

export function toApiDateTime(value: string): string {
  const normalized = value.trim().replace('T', ' ');
  const match = normalized.match(/^(\d{4}-\d{2}-\d{2}) (\d{2}:\d{2})(?::(\d{2}))?$/);
  if (!match) return normalized;
  return `${match[1]} ${match[2]}:${match[3] || '00'}`;
}

export function isValidApiDateTime(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(value)) return false;
  const parsed = dayjs(value);
  return parsed.isValid() && parsed.format('YYYY-MM-DD HH:mm:ss') === value;
}
