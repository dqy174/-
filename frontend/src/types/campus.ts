export type ActivityType = 'LECTURE' | 'TRAINING' | 'VOLUNTEER' | 'CLUB';
export type ActivityStatus = 'DRAFT' | 'PUBLISHED' | 'CANCELED' | 'FINISHED';
export type RegistrationStatus = 'SIGNED_UP' | 'WAITLISTED' | 'CANCELED' | 'CHECKED_IN';
export type NotificationType =
  | 'SIGNUP_SUCCESS'
  | 'WAITLISTED'
  | 'WAITLIST_PROMOTED'
  | 'ACTIVITY_CANCELED';

export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

export interface PageResult<T> {
  items: T[];
  pageNo: number;
  pageSize: number;
  total: number;
  totalPages: number;
}

export interface Activity {
  id: number;
  title: string;
  coverUrl?: string;
  activityType: ActivityType;
  location: string;
  startTime: string;
  endTime?: string;
  signupStartTime?: string;
  signupEndTime: string;
  capacity: number;
  signedUpCount: number;
  waitlistCount: number;
  description?: string;
  status: ActivityStatus;
}

export interface MyRegistration {
  registrationId: number;
  status: RegistrationStatus;
  waitlistNo: number | null;
}

export interface ActivityDetail extends Activity {
  endTime: string;
  signupStartTime: string;
  description: string;
  myRegistration?: MyRegistration | null;
}

export interface RegistrationItem {
  registrationId: number;
  registrationStatus: RegistrationStatus;
  waitlistNo: number | null;
  signedUpAt: string;
  activity: Pick<Activity, 'id' | 'title' | 'startTime' | 'location' | 'status'>;
}

export interface RegistrationResult {
  registrationId: number;
  activityId: number;
  status: RegistrationStatus;
  waitlistNo: number | null;
  signedUpAt: string;
}

export interface CancelResult {
  registrationId: number;
  status: 'CANCELED';
  promotedRegistrationId?: number | null;
}

export interface NotificationItem {
  id: number;
  activityId: number | null;
  notificationType: NotificationType;
  title: string;
  content: string;
  isRead: boolean | 0 | 1;
  createdAt: string;
}

export interface AdminRegistrationItem {
  registrationId: number;
  studentId: string;
  studentName: string;
  status: RegistrationStatus;
  waitlistNo: number | null;
  signedUpAt: string;
  checkedInAt: string | null;
}

export interface CreateActivityPayload {
  title: string;
  coverUrl?: string;
  activityType: ActivityType;
  location: string;
  startTime: string;
  endTime: string;
  signupStartTime: string;
  signupEndTime: string;
  capacity: number;
  description: string;
}

export interface CreateActivityResult {
  id: number;
  status: 'DRAFT';
}

export interface PublishActivityResult {
  id: number;
  status: 'PUBLISHED';
  publishedAt: string;
}

export interface CancelActivityResult {
  id: number;
  status: 'CANCELED';
  canceledAt: string;
  notifiedCount: number;
}

export interface CheckInResult {
  registrationId: number;
  status: 'CHECKED_IN';
  checkedInAt: string;
}

export interface ListParams {
  pageNo?: number;
  pageSize?: number;
}
