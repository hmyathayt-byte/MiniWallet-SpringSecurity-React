import React from 'react';
import { Outlet } from 'react-router-dom';
import type { Role } from '../types/models';

interface ProtectedRouteProps {
  allowedRoles: Role[];
}

export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({ allowedRoles: _allowedRoles }) => {
  // TODO: SECURITY - Enforce authentication and role-based route interception (redirect to /login or /unauthorized if !user or !allowedRoles.includes(user.role))
  return <Outlet />;
};
