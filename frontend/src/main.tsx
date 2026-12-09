// React 화면 진입점: Mantine 스타일을 불러오고, 주소 /app 아래에서 라우터와 App을 그린다.
import '@mantine/core/styles.css';
import '@mantine/notifications/styles.css';

import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router';
import { App, createQueryClient } from './App';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter basename="/app">
      <App queryClient={createQueryClient()} />
    </BrowserRouter>
  </StrictMode>,
);
