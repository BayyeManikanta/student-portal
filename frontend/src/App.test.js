import { render, screen } from '@testing-library/react';
import App from './App';

test('renders the student list link', () => {
  render(<App />);
  const linkElement = screen.getByText(/view students/i);
  expect(linkElement).toBeInTheDocument();
});
