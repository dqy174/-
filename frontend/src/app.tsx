import type { PropsWithChildren } from 'react';
import './app.scss';

/** 小程序根节点：页面状态和接口请求在各业务模块中维护。 */
export default function App({ children }: PropsWithChildren) {
  return children;
}
