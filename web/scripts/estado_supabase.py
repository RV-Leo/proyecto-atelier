"""Check whether Django-owned data already exists in Supabase."""

import os
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
os.environ.setdefault('DJANGO_SETTINGS_MODULE', 'atelier.settings')
os.environ.setdefault('ATELIER_USE_SUPABASE_DATABASE', '1')

import django
django.setup()

from django.apps import apps
from django.contrib.auth.models import Group, Permission
from django.contrib.contenttypes.models import ContentType
from django.db import connections

database = connections['supabase']
tables = set(database.introspection.table_names())
web_data = False
for model in apps.get_models():
    if model in (Group, Permission, ContentType):
        continue
    if model._meta.db_table in tables and model.objects.using('supabase').exists():
        web_data = True
        break

# A database with any user or application row is never cleared or seeded from
# the local fixture. The first import only runs against empty Django tables.
print('EXISTE' if web_data else 'IMPORTAR')
