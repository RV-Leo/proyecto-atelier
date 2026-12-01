"""Rutas principales del proyecto ATELIER (módulo web)."""

from django.conf import settings
from django.conf.urls.static import static
from django.contrib import admin
from django.urls import include, path

urlpatterns = [
    path('admin/', admin.site.urls),
    path('', include('core.urls')),
    path('catalogo/', include('catalogo.urls')),
    path('tendencias/', include('tendencias.urls')),
    path('disenador/', include('disenador.urls')),
    path('cuentas/', include('cuentas.urls')),
    path('informes/', include('core.urls_informes')),
    path('panel/', include('core.urls_panel')),
]

# Estas vistas se activan con DEBUG=False. CSRF usa la configuración anterior
# también durante el desarrollo, para no exponer la página técnica de Django.
handler400 = 'core.views.error_400'
handler403 = 'core.views.error_403'
handler404 = 'core.views.error_404'
handler500 = 'core.views.error_500'

if settings.DEBUG:
    urlpatterns += static(settings.MEDIA_URL, document_root=settings.MEDIA_ROOT)
    urlpatterns += static(settings.STATIC_URL, document_root=settings.STATICFILES_DIRS[0])
