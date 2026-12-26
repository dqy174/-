import Taro from '@tarojs/taro';
import { API_BASE_URL, ENABLE_MOCK } from '@/config/api';
import { mockRequest } from '@/services/mock';
import type { ApiResponse } from '@/types/campus';

const STUDENT_ID_STORAGE_KEY = 'campus_quota_student_id';
const TOKEN_STORAGE_KEY = 'campus_quota_token';

export class RequestError extends Error {
  code: string;

  constructor(message: string, code = 'SYSTEM_ERROR') {
    super(message);
    this.name = 'RequestError';
    this.code = code;
  }
}

export function getStudentId(): string {
  return Taro.getStorageSync(STUDENT_ID_STORAGE_KEY) || '20260001';
}

export function setStudentId(studentId: string): void {
  Taro.setStorageSync(STUDENT_ID_STORAGE_KEY, studentId.trim());
}

interface RequestOptions<T> {
  url: string;
  method?: 'GET' | 'POST';
  data?: T;
  showError?: boolean;
}

/**
 * 统一请求入口：注入模拟身份、预留 Token，并将后端统一响应转换为 data。
 * 所有业务接口必须经由此处请求，保证错误提示一致。
 */
export async function request<T, D = Record<string, never>>(
  options: RequestOptions<D>,
): Promise<T> {
  const { url, method = 'GET', data, showError = true } = options;

  try {
    let response: ApiResponse<T>;
    if (ENABLE_MOCK) {
      response = await mockRequest<T>({ url, method, data });
    } else {
      const token = Taro.getStorageSync(TOKEN_STORAGE_KEY);
      const result = await Taro.request<ApiResponse<T>>({
        url: `${API_BASE_URL}${url}`,
        method,
        data,
        header: {
          'content-type': 'application/json',
          // 第一版使用该请求头模拟登录身份。
          'X-Student-Id': getStudentId(),
          ...(token ? { Authorization: `Bearer ${token}` } : {}),
        },
      });
      response = result.data;
    }

    if (!response || response.code !== 200) {
      throw new RequestError(response?.message || '请求失败，请稍后重试', String(response?.code));
    }
    return response.data;
  } catch (error) {
    const requestError = error instanceof RequestError
      ? error
      : new RequestError((error as Error)?.message || '网络异常，请检查服务是否启动');
    if (showError) {
      Taro.showToast({ title: requestError.message, icon: 'none', duration: 2500 });
    }
    throw requestError;
  }
}
