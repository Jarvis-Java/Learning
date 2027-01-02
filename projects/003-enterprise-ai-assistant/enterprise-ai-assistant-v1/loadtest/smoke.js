import http from 'k6/http';
import { check, sleep } from 'k6';

const base = __ENV.BASE_URL || 'http://localhost:8080';
const username = __ENV.USERNAME || 'developer';
const password = __ENV.PASSWORD || 'change-me';

export const options = { vus: 1, iterations: 5, thresholds: { http_req_failed: ['rate<0.01'], http_req_duration: ['p(95)<1500'] } };

export default function () {
  const health = http.get(`${base}/actuator/health`);
  check(health, { 'health endpoint responds': r => r.status === 200 });
  const usage = http.get(`${base}/api/v1/usage/me`, {
    auth: { username, password },
    headers: { Accept: 'application/json' },
  });
  check(usage, { 'usage endpoint is authorized': r => r.status === 200 });
  sleep(1);
}