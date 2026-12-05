import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App';

const node = document.getElementById('root');
if (!node) throw new Error('Missing application root');
createRoot(node).render(<StrictMode><App /></StrictMode>);
