import { defineConfig, devices } from '@playwright/test';

// O front (Vite) roda em 5173 e faz proxy de /api para o Spring Boot (8082).
// Assim o navegador e as chamadas de preparação de dados usam a mesma origem
// e o mesmo cookie de sessão (JSESSIONID).
const BASE_URL = process.env.BASE_URL || 'http://localhost:5173';

// E2E_SEM_SERVIDORES=1 -> não sobe back nem front (já estão no ar, ou o ambiente
// de execução, como o GitHub Actions, sobe por conta própria).
const SEM_SERVIDORES = Boolean(process.env.E2E_SEM_SERVIDORES);

const MVNW = process.platform === 'win32' ? 'mvnw.cmd' : './mvnw';

export default defineConfig({
  testDir: './tests',
  fullyParallel: true,
  forbidOnly: Boolean(process.env.CI),
  retries: process.env.CI ? 1 : 0,
  workers: process.env.CI ? 2 : undefined,
  reporter: [['list'], ['html', { open: 'never' }]],

  use: {
    baseURL: BASE_URL,
    locale: 'pt-BR',
    // Fuso dos usuários do sistema (UFSCar). Importa para a exibição de datas.
    timezoneId: 'America/Sao_Paulo',
    trace: 'on-first-retry',
    screenshot: 'only-on-failure',
  },

  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
  ],

  // Pré-requisito: PostgreSQL e SeaweedFS no ar (docker compose up -d).
  webServer: SEM_SERVIDORES ? undefined : [
    {
      command: `${MVNW} spring-boot:run`,
      cwd: '..',
      url: 'http://localhost:8082/api/offers',
      timeout: 180_000,
      reuseExistingServer: true,
    },
    {
      command: 'npm run dev',
      cwd: '../frontend',
      url: 'http://localhost:5173',
      timeout: 60_000,
      reuseExistingServer: true,
    },
  ],
});
