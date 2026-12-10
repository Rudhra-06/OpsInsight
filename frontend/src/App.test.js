import { render, screen } from '@testing-library/react';
import App from './App';
import { getDepartments, getEmployees, getTasks } from './services/api';

jest.mock('./services/api', () => ({
  getTasks: jest.fn(),
  getDepartments: jest.fn(),
  getEmployees: jest.fn(),
}));

beforeEach(() => {
  getTasks.mockResolvedValue({ data: [] });
  getDepartments.mockResolvedValue({ data: [] });
  getEmployees.mockResolvedValue({ data: [] });
});

test('renders the OpsInsight overview', async () => {
  render(<App />);

  expect(await screen.findByRole('heading', { name: 'Business Overview' })).toBeInTheDocument();
  expect(screen.getByRole('heading', { name: 'Overview' })).toBeInTheDocument();
  expect(screen.getByText('Total Tasks')).toBeInTheDocument();
  expect(getTasks).toHaveBeenCalledTimes(1);
});
