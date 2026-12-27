from pathlib import Path
import json, re, shutil
import xml.etree.ElementTree as ET

app=Path('android/app')
src=app/'src/main'
v=json.loads(Path('release/version.json').read_text())
assert re.fullmatch(r'[0-9]+\.[0-9]+\.[0-9]+',v['versionName'])
assert 0 < v['versionCode'] < 2100000000
gradle=app/'build.gradle'
s=gradle.read_text()
s,n=re.subn(r'versionCode\s+\d+', 'versionCode '+str(v['versionCode']),s)
assert n==1
s,n=re.subn(r'versionName\s+["\'][^"\']+["\']','versionName "'+v['versionName']+'"',s)
assert n==1
gradle.write_text(s)
dest=src/'java/sn/tytoservices/dashkits/mobile/MainActivity.java'
assert dest.exists()
shutil.copy('release/MainActivity.java',dest)
manifest=src/'AndroidManifest.xml'
android='http://schemas.android.com/apk/res/android'
ET.register_namespace('android',android)
key='{'+android+'}'
tree=ET.parse(manifest)
root=tree.getroot()
ET.SubElement(root,'uses-permission',{key+'name':'android.permission.REQUEST_INSTALL_PACKAGES'})
provider=ET.SubElement(root.find('application'),'provider',{key+'name':'androidx.core.content.FileProvider',key+'authorities':v['applicationId']+'.updates',key+'exported':'false',key+'grantUriPermissions':'true'})
ET.SubElement(provider,'meta-data',{key+'name':'android.support.FILE_PROVIDER_PATHS',key+'resource':'@xml/update_paths'})
tree.write(manifest,encoding='utf-8',xml_declaration=True)
(src/'res/xml/update_paths.xml').write_text('<paths><cache-path name="updates" path="updates/" /></paths>')
