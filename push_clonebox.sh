set -e

read -p "الصق توكن GitHub واضغط Enter: " TOKEN
TOKEN=$(echo "$TOKEN" | tr -d '[:space:]')

GH_USER=$(curl -s -H "Authorization: token $TOKEN" https://api.github.com/user | grep -m1 '"login":' | sed -E 's/.*"login": *"([^"]+)".*/\1/')
if [ -z "$GH_USER" ]; then
  echo "❌ التوكن غير صالح!"
  exit 1
fi

echo "✅ أهلاً: $GH_USER"
echo "⏳ جاري إنشاء مستودع CloneBox على حسابك..."

curl -s -X POST -H "Authorization: token $TOKEN" \
  -H "Accept: application/vnd.github+json" \
  https://api.github.com/user/repos \
  -d '{"name":"CloneBox","private":false}' > /dev/null || true

git init
git branch -M main
git config user.name "$GH_USER"
git config user.email "${GH_USER}@users.noreply.github.com"
git add .
git commit -m "Release CloneBox Flagship MD3" || true
git remote remove origin 2>/dev/null || true
git remote add origin "https://${GH_USER}:${TOKEN}@github.com/${GH_USER}/CloneBox.git"
git push -u origin main --force
git remote set-url origin "https://github.com/${GH_USER}/CloneBox.git"

echo "🚀 تم رفع المشروع بنجاح! جاري بناء CloneBox على GitHub..."
while true; do
  sleep 10
  RUN_INFO=$(curl -s -H "Authorization: token $TOKEN" "https://api.github.com/repos/${GH_USER}/CloneBox/actions/runs?per_page=1")
  STATUS=$(echo "$RUN_INFO" | grep -m1 '"status":' | sed -E 's/.*"status": *"([^"]+)".*/\1/')
  CONCLUSION=$(echo "$RUN_INFO" | grep -m1 '"conclusion":' | sed -E 's/.*"conclusion": *"?([^",}]+)"?.*/\1/')
  echo "⏳ الحالة: $STATUS..."
  if [ "$STATUS" = "completed" ]; then
    break
  fi
done

if [ "$CONCLUSION" != "success" ]; then
  echo "❌ فشل البناء ($CONCLUSION)!"
  exit 1
fi

echo "📥 اكتمل البناء بنجاح! جاري تحميل الـ APK لجهازك..."
ARTIFACTS_URL=$(echo "$RUN_INFO" | grep -m1 '"artifacts_url":' | sed -E 's/.*"artifacts_url": *"([^"]+)".*/\1/')
ARTIFACT_URL=$(curl -s -H "Authorization: token $TOKEN" "$ARTIFACTS_URL" | grep -m1 '"archive_download_url":' | sed -E 's/.*"archive_download_url": *"([^"]+)".*/\1/')
ZIP_URL=$(curl -s -o /dev/null -w "%{redirect_url}" -H "Authorization: token $TOKEN" "$ARTIFACT_URL")
curl -fL --progress-bar -o ~/CloneBox.zip "${ZIP_URL:-$ARTIFACT_URL}"

mkdir -p ~/apk_clonebox
rm -rf ~/apk_clonebox/*
unzip -o ~/CloneBox.zip -d ~/apk_clonebox
mv ~/apk_clonebox/app-debug.apk ~/apk_clonebox/CloneBox.apk
cp -f ~/apk_clonebox/CloneBox.apk /sdcard/Download/CloneBox.apk

command -v python3 >/dev/null 2>&1 || pkg install -y python
pkill -f "http.server" >/dev/null 2>&1 || true

echo ""
echo "🎉 مبروك! اكتمل بناء CloneBox بنجاح!"
echo "🌐 افتح متصفح Chrome الآن وادخل هذا الرابط للتحميل والتثبيت فوراً:"
echo "http://127.0.0.1:8080/CloneBox.apk"
echo ""
echo "📁 أو ادخل لمدير الملفات (ملفاتي) بمجلد Download وثبت: CloneBox.apk"

python3 -m http.server 8080 -d ~/apk_clonebox
