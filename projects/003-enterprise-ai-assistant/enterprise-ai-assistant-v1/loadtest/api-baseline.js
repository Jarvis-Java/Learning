import http from 'k6/http';
import { check, sleep } from 'k6';

const base = __ENV.BASE_URL || 'http://localhost:8080';
const username = __ENV.USERNAME || 'developer';
const password = __ENV.PASSWORD || 'change-me';

export const options = {
  stages: [{ duration: '1m', target: 2 }, { duration: '3m', target: 10 }, { duration: '1m', target: 0 }],
  thresholds: { http_req_failed: ['rate<0.02'], http_req_duration: ['p(95)<1500', 'p(99)<3000'] },
};

export default function () {
  const response = http.get(`${base}/api/v1/usage/me`, { auth: { username, password }, headers: { Accept: 'application/json' } });
  check(response, { 'usage API returns 200': r => r.status === 200 });
  sleep(1);
}