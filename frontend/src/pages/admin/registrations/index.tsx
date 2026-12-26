import { useCallback, useEffect, useState } from 'react';
import { Button, Text, View } from '@tarojs/components';
import Taro, { usePullDownRefresh, useReachBottom, useRouter } from '@tarojs/taro';
import PageState from '@/components/page-state';
import { campusService } from '@/services/campus';
import type { AdminRegistrationItem, RegistrationStatus } from '@/types/campus';
import { formatTime, REGISTRATION_STATUS_LABEL } from '@/utils/campus';
import './index.scss';

const filters: Array<{ label: string; value?: RegistrationStatus }> = [
  { label: '全部' },
  { label: '已报名', value: 'SIGNED_UP' },
  { label: '候补', value: 'WAITLISTED' },
  { label: '已签到', value: 'CHECKED_IN' },
];

export default function AdminRegistrationsPage() {
  const router = useRouter();
  const activityId = Number(router.params.activityId);
  const [items, setItems] = useState<AdminRegistrationItem[]>([]);
  const [status, setStatus] = useState<RegistrationStatus>();
  const [pageNo, setPageNo] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [failed, setFailed] = useState(false);
  const [checkingId, setCheckingId] = useState<number>();

  const load = useCallback(async (page = 1, append = false) => {
    if (!activityId) return;
    append ? setLoadingMore(true) : setLoading(true);
    setFailed(false);
    try {
      const result = await campusService.getAdminRegistrations(activityId, {
        pageNo: page,
        pageSize: 20,
        status,
      });
      setItems((previous) => (append ? [...previous, ...result.items] : result.items));
      setPageNo(result.pageNo);
      setTotalPages(result.totalPages);
    } catch (error) {
      console.error('[AdminRegistrations] load failed', error);
      setFailed(true);
    } finally {
      setLoading(false);
      setLoadingMore(false);
      Taro.stopPullDownRefresh();
    }
  }, [activityId, status]);

  useEffect(() => { load(1); }, [load]);
  usePullDownRefresh(() => load(1));
  useReachBottom(() => {
    if (!loadingMore && pageNo < totalPages) load(pageNo + 1, true);
  });

  const checkIn = (item: AdminRegistrationItem) => Taro.showModal({
    title: '确认签到',
    content: `确认${item.studentName}到场？`,
    success: async ({ confirm }) => {
      if (!confirm) return;
      setCheckingId(item.registrationId);
      try {
        await campusService.checkIn(activityId, item.registrationId);
        Taro.showToast({ title: '签到成功', icon: 'success' });
        load(1);
      } catch (error) {
        console.error('[AdminRegistrations] check-in failed', error);
      } finally {
        setCheckingId(undefined);
      }
    },
  });

  return (
    <View className='page roster-page'>
      <View className='admin-mode'><Text className='admin-mode-title'>管理员模式</Text><Text className='admin-mode-desc'>仅展示后端返回的真实报名信息</Text></View>
      <Text className='activity-name'>{router.params.title || '活动报名名单'}</Text>
      <View className='filters'>
        {filters.map((filter) => <Text key={filter.label} className={`filter ${status === filter.value ? 'active' : ''}`} onClick={() => setStatus(filter.value)}>{filter.label}</Text>)}
      </View>
      {loading ? <PageState type='loading' /> : null}
      {!loading && failed ? <PageState type='error' onRetry={() => load(1)} /> : null}
      {!loading && !failed && items.length === 0 ? <PageState type='empty' text='暂无报名记录' /> : null}
      {!loading && !failed ? items.map((item) => (
        <View className='roster-card' key={item.registrationId}>
          <View className='name-row'>
            <View>
              <Text className='name'>{item.studentName}</Text>
              <Text className='student-id'>{item.studentId}</Text>
            </View>
            <Text className={`badge ${item.status.toLowerCase()}`}>{REGISTRATION_STATUS_LABEL[item.status]}{item.status === 'WAITLISTED' && item.waitlistNo ? ` · ${item.waitlistNo}号` : ''}</Text>
          </View>
          <Text className='meta'>报名时间：{formatTime(item.signedUpAt)}</Text>
          {item.checkedInAt ? <Text className='meta'>签到时间：{formatTime(item.checkedInAt)}</Text> : null}
          {item.status === 'SIGNED_UP' ? <Button className='checkin' loading={checkingId === item.registrationId} onClick={() => checkIn(item)}>签到</Button> : null}
        </View>
      )) : null}
      {loadingMore ? <Text className='more'>加载更多中...</Text> : null}
      {!loading && items.length > 0 && pageNo >= totalPages ? <Text className='more'>没有更多报名记录了</Text> : null}
    </View>
  );
}
