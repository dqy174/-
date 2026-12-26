import { useCallback, useEffect, useState } from 'react';
import { Button, Text, View } from '@tarojs/components';
import Taro, { useDidShow, usePullDownRefresh, useReachBottom } from '@tarojs/taro';
import PageState from '@/components/page-state';
import { campusService } from '@/services/campus';
import type { RegistrationItem, RegistrationStatus } from '@/types/campus';
import { formatTime, isCancellationClosed, REGISTRATION_STATUS_LABEL } from '@/utils/campus';
import './index.scss';

const tabs: Array<{ label: string; value?: RegistrationStatus }> = [
  { label: '全部' },
  { label: '已报名', value: 'SIGNED_UP' },
  { label: '候补', value: 'WAITLISTED' },
  { label: '已取消', value: 'CANCELED' },
  { label: '已签到', value: 'CHECKED_IN' },
];

export default function RegistrationsPage() {
  const [items, setItems] = useState<RegistrationItem[]>([]);
  const [status, setStatus] = useState<RegistrationStatus>();
  const [pageNo, setPageNo] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [failed, setFailed] = useState(false);

  const load = useCallback(async (page = 1, append = false) => {
    append ? setLoadingMore(true) : setLoading(true);
    setFailed(false);
    try {
      const result = await campusService.getMyRegistrations({ pageNo: page, pageSize: 20, status });
      setItems((previous) => append ? [...previous, ...result.items] : result.items);
      setPageNo(result.pageNo);
      setTotalPages(result.totalPages);
    } catch (error) {
      console.error('[Registrations] load failed', error);
      setFailed(true);
    } finally {
      setLoading(false);
      setLoadingMore(false);
      Taro.stopPullDownRefresh();
    }
  }, [status]);

  useEffect(() => { load(1); }, [load]);
  useDidShow(() => { if (!loading) load(1); });
  usePullDownRefresh(() => load(1));
  useReachBottom(() => { if (!loadingMore && pageNo < totalPages) load(pageNo + 1, true); });

  const cancel = (item: RegistrationItem) => {
    if (isCancellationClosed(item.activity.startTime)) {
      Taro.showToast({ title: '活动开始前24小时内不可取消报名', icon: 'none' });
      return;
    }
    Taro.showModal({
      title: '确认取消',
      content: '取消后可能由候补用户递补，是否继续？',
      success: async ({ confirm }) => {
        if (!confirm) return;
        try {
          await campusService.cancelRegistration(item.registrationId);
          Taro.showToast({ title: '已取消报名', icon: 'success' });
          await load(1);
        } catch (error) {
          console.error('[Registrations] cancel failed', error);
        }
      },
    });
  };

  return (
    <View className='page registrations-page'>
      <View className='tabs'>
        {tabs.map((tab) => <Text key={tab.label} className={`tab ${status === tab.value ? 'active' : ''}`} onClick={() => setStatus(tab.value)}>{tab.label}</Text>)}
      </View>
      {loading ? <PageState type='loading' /> : null}
      {!loading && failed ? <PageState type='error' onRetry={() => load(1)} /> : null}
      {!loading && !failed && items.length === 0 ? <PageState type='empty' text='还没有报名记录' /> : null}
      {!loading && !failed ? items.map((item) => (
        <View className='registration-card' key={item.registrationId} onClick={() => Taro.navigateTo({ url: `/pages/activity-detail/index?id=${item.activity.id}` })}>
          <View className='card-head'>
            <Text className='card-title'>{item.activity.title}</Text>
            <Text className={`badge ${item.registrationStatus.toLowerCase()}`}>{REGISTRATION_STATUS_LABEL[item.registrationStatus]}{item.registrationStatus === 'WAITLISTED' && item.waitlistNo ? ` · ${item.waitlistNo}号` : ''}</Text>
          </View>
          <Text className='meta'>{formatTime(item.activity.startTime)} · {item.activity.location}</Text>
          <Text className='meta'>报名时间：{formatTime(item.signedUpAt)}</Text>
          {['SIGNED_UP', 'WAITLISTED'].includes(item.registrationStatus) ? <Button className='small-cancel' onClick={(event) => { event.stopPropagation(); cancel(item); }}>取消报名</Button> : null}
        </View>
      )) : null}
      {loadingMore ? <Text className='more'>加载更多中...</Text> : null}
      {!loading && items.length > 0 && pageNo >= totalPages ? <Text className='more'>没有更多报名记录了</Text> : null}
    </View>
  );
}
