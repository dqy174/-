import { Button, Text, View } from '@tarojs/components';
import styles from './index.module.scss';

interface PageStateProps {
  type: 'loading' | 'empty' | 'error';
  text?: string;
  onRetry?: () => void;
}

export default function PageState({ type, text, onRetry }: PageStateProps) {
  const title = text || (type === 'loading' ? '加载中...' : type === 'empty' ? '暂无内容' : '加载失败，请稍后重试');
  return (
    <View className={styles.wrap}>
      <Text className={styles.icon}>{type === 'loading' ? '···' : type === 'empty' ? '◇' : '!'}</Text>
      <Text className={styles.text}>{title}</Text>
      {type === 'error' && onRetry ? <Button className={styles.retry} onClick={onRetry}>重新加载</Button> : null}
    </View>
  );
}
