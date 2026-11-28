// What to tell the driver while the page can't reach the phone; no DOM here.
import { NO_WEBTRANSPORT, REJECTED, type Status } from './connection';

export type HelpKind = 'connecting' | 'unreachable' | 'code' | 'handshake' | 'browser';

export interface Help {
  kind: HelpKind;
  title: string;
  /** What went wrong, in the connection's words (retry countdown removed); '' if nothing yet. */
  detail: string;
  steps: string[];
  /** A "Retry now" button makes sense (the connection retries by itself otherwise). */
  retry: boolean;
}

const HOTSPOT = '차가 폰의 핫스팟(Wi-Fi)에 연결되어 있나요?';
const RUNNING = 'TSLink가 켜져 있나요? 폰에서 열어보세요: 상태가 Ready여야 합니다.';
const CODE_AGAIN = '페어링 코드가 바뀌었나요? 페어링을 탭하고 TSLink로 QR 코드를 스캔하거나 새 코드를 입력하세요.';
const ADDRESS = '그래도 안 되나요? 페어링에서 폰 주소를 확인하세요.';

/** The connection's error text without the " · retrying in Ns" suffix. */
export const errorText = (text: string): string => text.replace(/ · retrying in .*$/, '');

/** The kind of trouble behind an error status text. */
export function helpKind(text: string): HelpKind {
  const t = errorText(text);
  if (t === NO_WEBTRANSPORT) return 'browser';
  if (t.startsWith(REJECTED) || t.startsWith('No pairing code')) return 'code';
  if (/handshake|certificate/i.test(t)) return 'handshake';
  return 'unreachable';
}

const HELP: Record<HelpKind, Omit<Help, 'detail' | 'retry'>> = {
  connecting: { kind: 'connecting', title: '폰에 연결하는 중…', steps: [HOTSPOT, RUNNING, CODE_AGAIN] },
  unreachable: { kind: 'unreachable', title: '폰에 연결할 수 없습니다', steps: [HOTSPOT, RUNNING, ADDRESS] },
  code: {
    kind: 'code', title: '폰이 페어링 코드를 받아들이지 않았습니다',
    steps: ['폰의 페어링 코드가 바뀌었을 수 있습니다.', '페어링을 탭한 후 TSLink에서 Pair a car를 탭하고 QR 코드를 스캔하세요.', '또는 폰에 표시된 코드를 다시 입력하세요.'],
  },
  // A wrong code, a phone that isn't listening and an unreachable phone all look like this.
  handshake: {
    kind: 'handshake', title: '폰이 보안 연결에 응답하지 않았습니다',
    steps: [HOTSPOT, RUNNING, CODE_AGAIN, '차와 폰의 날짜·시간이 맞나요?'],
  },
  browser: {
    kind: 'browser', title: '이 브라우저는 연결할 수 없습니다',
    steps: ['TSLink는 WebTransport가 필요하지만 이 브라우저에는 없습니다.', '차의 소프트웨어 업데이트 후 내장 브라우저를 쓰거나, 최신 Chrome 또는 Edge를 사용하세요.'],
  },
};

/**
 * Help for a status: null when connected or idle (the pairing screen covers
 * "not paired"). Connecting shows the last error's help if there was one,
 * so the panel doesn't flip back and forth between retries.
 */
export function helpFor(st: Status, lastError: string | null): Help | null {
  if (st.s === 'error') {
    const kind = helpKind(st.text);
    return { ...HELP[kind], detail: errorText(st.text), retry: kind !== 'browser' };
  }
  if (st.s === 'connecting') {
    if (lastError) return { ...HELP[helpKind(lastError)], detail: 'Trying again…', retry: false };
    return { ...HELP.connecting, detail: '', retry: false };
  }
  return null;
}
