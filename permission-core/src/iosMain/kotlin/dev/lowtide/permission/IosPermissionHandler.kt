package dev.lowtide.permission

/**
 * The iOS placeholder for a permission's implementation.
 *
 * Empty for now: the iOS controller is a later design round, so every permission module ships an
 * iOS handler that does nothing and the object still compiles in `commonMain`. When the iOS
 * controller lands, its per-permission members (framework, authorization query) are added here.
 */
@PermissionModuleApi
public interface IosPermissionHandler : PermissionHandler
