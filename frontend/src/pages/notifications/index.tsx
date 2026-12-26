import { useCallback, useEffect, useState } from 'react';
import { Text, View } from '@tarojs/components';
import Taro, { usePullDownRefresh, useReachBottom } from '@tarojs/taro';
import PageState from '@/components/page-state';
import { campusService } from '@/services/campus';
import type { NotificationItem } from '@/types/campus';
import { formatTime } from '@/utils/campus';
import './index.scss';

export default function NotificationsPage() {
  const [items, setItems] = useState<NotificationItem[]>([]);
  const [pageNo, setPageNo] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [failed, setFailed] = useState(false);

  const load = useCallback(async (page = 1, append = false) => {
    append ? setLoadingMore(true) : setLoading(true);
    setFailed(false);
    try {
      const result = await campusService.getNotifications({ pageNo: page, pageSize: 20 });
      setItems((previous) => (append ? [...previous, ...result.items] : result.items));
      setPageNo(result.pageNo);
      setTotalPages(result.totalPages);
    } catch (error) {
      console.error('[Notifications] load failed', error);
      setFailed(true);
    } finally {
      setLoading(false);
      setLoadingMore(false);
      Taro.stopPullDownRefresh();
    }
  }, []);

  useEffect(() => { load(1); }, [load]);
  usePullDownRefresh(() => load(1));
  useReachBottom(() => {
    if (!loadingMore && pageNo < totalPages) load(pageNo + 1, true);
  });

  return (
    <View className='page notification-page'>
      {loading ? <PageState type='loading' /> : null}
      {!loading && failed ? <PageState type='error' onRetry={() => load(1)} /> : null}
      {!loading && !failed && items.length === 0 ? <PageState type='empty' text='暂无通知' /> : null}
      {!loading && !failed ? items.map((item) => (
        <View className={`notice-card ${Boolean(item.isRead) ? 'read' : ''}`} key={item.id}>
          <View className='notice-head'>
            <Text className='notice-title'>{item.title}</Text>
            {!item.isRead ? <Text className='dot' /> : null}
          </View>
          <Text className='content'>{item.content}</Text>
          <Text className='time'>{formatTime(item.createdAt)}</Text>
          {item.activityId ? <Text className='detail-link' onClick={() => Taro.navigateTo({ url: `/pages/activity-detail/index?id=${item.activityId}` })}>查看活动详情</Text> : null}
        </View>
      )) : null}
      {loadingMore ? <Text className='more'>加载更多中...</Text> : null}
      {!loading && items.length > 0 && pageNo >= totalPages ? <Text className='more'>没有更多通知了</Text> : null}
    </View>
  );
}
