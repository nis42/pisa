package com.pisa.app.core.platform

/**
 * `true` on touch-first platforms (Android, iOS), where pull-to-refresh is the natural way to reload.
 * `false` on desktop and web, where the pointer can't pull a list down and a reload button is used.
 */
expect val isTouchFirstPlatform: Boolean
