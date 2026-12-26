import { useCallback, useEffect, useMemo, useState } from 'react';
import { Button, Text, View } from '@tarojs/components';
import Taro, { usePullDownRefresh, useReachBottom } from '@tarojs/taro';
import ActivityCard from '@/components/activity-card';
import PageState from '@/components/page-state';
import { campusService } from '@/services/campus';
import type { Activity, ActivityStatus, ActivityType } from '@/types/campus';
import { ACTIVITY_TYPE_LABEL } from '@/utils/campus';
import './index.scss';

const typeOptions: Array<{ label: string; value?: ActivityType }> = [
  { label: '全部' },
  ...Object.entries(ACTIVITY_TYPE_LABEL).map(([value, label]) => ({ label, value: value as ActivityType })),
];

const statusOptions: Array<{ label: string; value?: ActivityStatus }> = [
  { label: '全部' },
  { label: '进行中', value: 'PUBLISHED' },
  { label: '已结束', value: 'FINISHED' },
];

export default function ActivityListPage() {
  const [items, setItems] = useState<Activity[]>([]);
  const [activityType, setActivityType] = useState<ActivityType | undefined>();
  const [status, setStatus] = useState<ActivityStatus | undefined>();
  const [pageNo, setPageNo] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [failed, setFailed] = useState(false);

  const load = useCallback(async (page = 1, append = false) => {
    append ? setLoadingMore(true) : setLoading(true);
    setFailed(false);
    try {
      const result = await campusService.getActivities({ pageNo: page, pageSize: 10, activityType, status: status || 'PUBLISHED,FINISHED' });
      setItems((previous) => (append ? [...previous, ...result.items] : result.items));
      setPageNo(result.pageNo);
      setTotalPages(result.totalPages);
    } catch {
      setFailed(true);
    } finally {
      setLoading(false);
      setLoadingMore(false);
      Taro.stopPullDownRefresh();
    }
  }, [activityType, status]);

  const visibleItems = useMemo(
    () => (status ? items.filter((item) => item.status === status) : items),
    [items, status],
  );

  useEffect(() => { load(1); }, [load]);
  usePullDownRefresh(() => load(1));
  useReachBottom(() => {
    if (!loadingMore && pageNo < totalPages) load(pageNo + 1, true);
  });

  return (
    <View className='page activity-page'>
      <View className='hero'>
        <Text className='hero-eyebrow'>CampusQuota</Text>
        <Text className='hero-title'>知行约</Text>
        <Text className='hero-desc'>发现校园成长机会，记录每一次参与。</Text>
      </View>
      <View className='identity-bar'>
        <Text>当前身份：{Taro.getStorageSync('campus_quota_student_id') || '20260001'}</Text>
        <Text className='identity-link' onClick={() => Taro.navigateTo({ url: '/pages/registrations/index' })}>我的报名</Text>
      </View>
      <Text className='filter-label'>活动类型</Text>
      <View className='chips'>
        {typeOptions.map((option) => <Text key={option.label} className={`chip ${activityType === option.value ? 'active' : ''}`} onClick={() => setActivityType(option.value)}>{option.label}</Text>)}
      </View>
      <Text className='filter-label'>活动状态</Text>
      <View className='chips'>
        {statusOptions.map((option) => <Text key={option.label} className={`chip ${status === option.value ? 'active' : ''}`} onClick={() => setStatus(option.value)}>{option.label}</Text>)}
      </View>
      <View className='quick-links'>
        <Text onClick={() => Taro.navigateTo({ url: '/pages/notifications/index' })}>通知中心</Text>
      </View>
      <View className='list'>
        {loading ? <PageState type='loading' /> : null}
        {!loading && failed ? <PageState type='error' onRetry={() => load(1)} /> : null}
        {!loading && !failed && visibleItems.length === 0 ? <PageState type='empty' text='暂无符合条件的活动' /> : null}
        {!loading && !failed ? visibleItems.map((item) => <ActivityCard key={item.id} item={item} onClick={() => Taro.navigateTo({ url: `/pages/activity-detail/index?id=${item.id}` })} />) : null}
        {loadingMore ? <Text className='more'>加载更多中...</Text> : null}
        {!loading && items.length > 0 && pageNo >= totalPages ? <Text className='more'>没有更多活动了</Text> : null}
      </View>
      <Button className='float-button' onClick={() => Taro.navigateTo({ url: '/pages/registrations/index' })}>我的报名</Button>
    </View>
  );
}
