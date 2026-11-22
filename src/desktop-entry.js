'use strict';
// Builds freedesktop .desktop files (used for the app launcher and for autostart on Linux).
// Pure module: no Electron imports, so it can be used from plain Node scripts too.

// Quote one argument per the Desktop Entry spec "Exec" rules.
function quoteArg(arg) {
  if (/^[A-Za-z0-9_\-./=:+,@]+$/.test(arg)) return arg;
  return `"${String(arg).replace(/(["`$\\])/g, '\\$1')}"`;
}

function build({ args, icon, autostart = false }) {
  const lines = [
    '[Desktop Entry]',
    'Type=Application',
    'Name=WikiRand',
    'Comment=Random Wikipedia article widget',
    'Comment[fa]=ویجت مطلب تصادفی از ویکی‌پدیا',
    `Exec=${args.map(quoteArg).join(' ')}`,
    `Icon=${icon}`,
    'Terminal=false',
    'Categories=Education;Utility;',
    'StartupWMClass=wikirand',
  ];
  if (autostart) lines.push('X-GNOME-Autostart-enabled=true', 'X-GNOME-Autostart-Delay=5');
  return lines.join('\n') + '\n';
}

module.exports = { build, quoteArg };
