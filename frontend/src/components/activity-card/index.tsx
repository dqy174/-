import { Text, View } from '@tarojs/components';
import type { Activity } from '@/types/campus';
import { ACTIVITY_STATUS_LABEL, ACTIVITY_TYPE_LABEL, formatTime, getRemainingCapacity } from '@/utils/campus';
import styles from './index.module.scss';

interface ActivityCardProps {
  item: Activity;
  onClick: () => void;
  showStatus?: boolean;
}

export default function ActivityCard({ item, onClick, showStatus = false }: ActivityCardProps) {
  const remaining = getRemainingCapacity(item.capacity, item.signedUpCount);
  return (
    <View className={styles.card} onClick={onClick}>
      <View className={`${styles.cover} ${styles[`cover${item.activityType}`]}`}>
        <Text>{ACTIVITY_TYPE_LABEL[item.activityType]}</Text>
      </View>
      <View className={styles.content}>
        <View className={styles.titleRow}>
          <Text className={styles.title}>{item.title}</Text>
          {showStatus ? <Text className={styles.status}>{ACTIVITY_STATUS_LABEL[item.status]}</Text> : null}
        </View>
        <Text className={styles.meta}>{formatTime(item.startTime)} · {item.location}</Text>
        <View className={styles.bottom}>
          <Text className={remaining > 0 ? styles.available : styles.full}>
            {remaining > 0 ? `剩余 ${remaining} 个名额` : `名额已满 · ${item.waitlistCount} 人候补`}
          </Text>
          <Text className={styles.arrow}>›</Text>
        </View>
      </View>
    </View>
  );
}
