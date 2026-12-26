import { useCallback, useEffect, useState } from 'react';
import { Button, Text, View } from '@tarojs/components';
import Taro, { useDidShow, useRouter } from '@tarojs/taro';
import PageState from '@/components/page-state';
import { campusService } from '@/services/campus';
import type { ActivityDetail } from '@/types/campus';
import { ACTIVITY_TYPE_LABEL, formatTime, getRemainingCapacity, isCancellationClosed, REGISTRATION_STATUS_LABEL } from '@/utils/campus';
import './index.scss';

export default function ActivityDetailPage() {
  const router = useRouter();
  const activityId = Number(router.params.id);
  const [detail, setDetail] = useState<ActivityDetail>();
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const load = useCallback(async () => {
    if (!activityId) return;
    setLoading(true); setFailed(false);
    try { setDetail(await campusService.getActivityDetail(activityId)); } catch { setFailed(true); } finally { setLoading(false); }
  }, [activityId]);
  useEffect(() => { load(); }, [load]);
  useDidShow(() => { if (detail) load(); });

  const confirmAction = (title: string, content: string, action: () => Promise<void>) => {
    Taro.showModal({
      title,
      content,
      success: async ({ confirm }) => {
        if (!confirm) return;
        setSubmitting(true);
        try {
          await action();
        } catch (error) {
          console.error('[ActivityDetail] action failed', error);
        } finally {
          setSubmitting(false);
        }
      },
    });
  };
  const register = () => confirmAction('确认提交', detail && getRemainingCapacity(detail.capacity, detail.signedUpCount) > 0 ? '确认报名该活动？' : '当前名额已满，确认进入候补队列？', async () => {
    await campusService.register(activityId); Taro.showToast({ title: '提交成功', icon: 'success' }); await load();
  });
  const cancel = () => {
    if (!detail?.myRegistration) return;
    if (isCancellationClosed(detail.startTime)) {
      Taro.showToast({ title: '活动开始前24小时内不可取消报名', icon: 'none' });
      return;
    }
    confirmAction('确认取消', '取消后可能由候补用户递补，是否继续？', async () => {
      await campusService.cancelRegistration(detail.myRegistration!.registrationId); Taro.showToast({ title: '已取消报名', icon: 'success' }); await load();
    });
  };

  if (loading) return <View className='page'><PageState type='loading' /></View>;
  if (failed || !detail) return <View className='page'><PageState type='error' onRetry={load} /></View>;
  const remaining = getRemainingCapacity(detail.capacity, detail.signedUpCount);
  const registration = detail.myRegistration?.status === 'CANCELED' ? null : detail.myRegistration;
  const canCancel = registration && ['SIGNED_UP', 'WAITLISTED'].includes(registration.status) && !isCancellationClosed(detail.startTime);

  const buttonText = registration
    ? registration.status === 'CHECKED_IN' ? '已签到' : registration.status === 'WAITLISTED' ? `候补中${registration.waitlistNo ? ` · 第 ${registration.waitlistNo} 位` : ''}` : '报名成功'
    : remaining > 0 ? '立即报名' : '进入候补';

  return <View className='page detail-page'>
    <View className={`detail-cover cover-${detail.activityType}`}><Text>{ACTIVITY_TYPE_LABEL[detail.activityType]}</Text></View>
    <View className='detail-card'>
      <Text className='type'>{ACTIVITY_TYPE_LABEL[detail.activityType]}</Text>
      <Text className='title'>{detail.title}</Text>
      <View className='stat-row'><View><Text className='stat-number'>{remaining}</Text><Text className='stat-label'>剩余名额</Text></View><View><Text className='stat-number'>{detail.waitlistCount}</Text><Text className='stat-label'>当前候补</Text></View><View><Text className='stat-number'>{detail.capacity}</Text><Text className='stat-label'>总名额</Text></View></View>
      {registration ? <View className={`registration-banner ${registration.status.toLowerCase()}`}><Text>{REGISTRATION_STATUS_LABEL[registration.status]}{registration.status === 'WAITLISTED' && registration.waitlistNo ? `（第 ${registration.waitlistNo} 位）` : ''}</Text></View> : null}
    </View>
    <View className='section'><Text className='section-title'>活动时间</Text><Text className='line'>{formatTime(detail.startTime)} 至 {formatTime(detail.endTime)}</Text><Text className='line'>报名时间：{formatTime(detail.signupStartTime)} 至 {formatTime(detail.signupEndTime)}</Text><Text className='line'>地点：{detail.location}</Text></View>
    <View className='section'><Text className='section-title'>活动说明</Text><Text className='description'>{detail.description}</Text></View>
    <View className='bottom-bar'>
      {canCancel ? <Button className='cancel-button' loading={submitting} onClick={cancel}>取消报名</Button> : null}
      {!registration ? <Button className='action-button' loading={submitting} onClick={register}>{buttonText}</Button> : null}
      {registration && !canCancel ? <Button className='action-button' disabled>{buttonText}</Button> : null}
    </View>
  </View>;
}
