set -e

read -p "الصق توكن GitHub واضغط Enter: " TOKEN
TOKEN=$(echo "$TOKEN" | tr -d '[:space:]')

GH_USER=$(curl -s -H "Authorization: token $TOKEN" https://api.github.com/user | grep -m1 '"login":' | sed -E 's/.*"login": *"([^"]+)".*/\1/')
if [ -z "$GH_USER" ]; then
  echo "❌ التوكن غير صالح!"
  exit 1
fi

git add .
git commit -m "Fix logo 404, native cloner without webview, InfiniteClone layout" || true
LOCAL_SHA=$(git rev-parse HEAD)

git remote set-url origin "https://${GH_USER}:${TOKEN}@github.com/${GH_USER}/CloneBox.git"
git push -u origin main --force
git remote set-url origin "https://github.com/${GH_USER}/CloneBox.git"

echo "🚀 تم الرفع بنجاح! جاري بناء InfiniteClone على GitHub..."
while true; do
  sleep 8
  RUN_INFO=$(curl -s -H "Authorization: token $TOKEN" "https://api.github.com/repos/${GH_USER}/CloneBox/actions/runs?per_page=1")
  if echo "$RUN_INFO" | grep -q "$LOCAL_SHA"; then
    STATUS=$(echo "$RUN_INFO" | grep -m1 '"status":' | sed -E 's/.*"status": *"([^"]+)".*/\1/')
    CONCLUSION=$(echo "$RUN_INFO" | grep -m1 '"conclusion":' | sed -E 's/.*"conclusion": *"?([^",}]+)"?.*/\1/')
    echo "⏳ الحالة: $STATUS..."
    if [ "$STATUS" = "completed" ]; then
      break
    fi
  else
    echo "⏳ في انتظار بدء البناء..."
  fi
done

if [ "$CONCLUSION" != "success" ]; then
  echo "❌ فشل البناء ($CONCLUSION)! افتح الرابط لمعاينة الخطأ:"
  echo "https://github.com/${GH_USER}/CloneBox/actions"
  exit 1
fi

echo "📥 اكتمل البناء بنجاح! جاري تنزيل InfiniteClone.apk لجهازك..."
ARTIFACTS_URL=$(echo "$RUN_INFO" | grep -m1 '"artifacts_url":' | sed -E 's/.*"artifacts_url": *"([^"]+)".*/\1/')
ARTIFACT_URL=$(curl -s -H "Authorization: token $TOKEN" "$ARTIFACTS_URL" | grep -m1 '"archive_download_url":' | sed -E 's/.*"archive_download_url": *"([^"]+)".*/\1/')
ZIP_URL=$(curl -s -o /dev/null -w "%{redirect_url}" -H "Authorization: token $TOKEN" "$ARTIFACT_URL")
curl -fL --progress-bar -o ~/InfiniteClone.zip "${ZIP_URL:-$ARTIFACT_URL}"

mkdir -p ~/apk_clonebox
rm -rf ~/apk_clonebox/*
unzip -o ~/InfiniteClone.zip -d ~/apk_clonebox
mv ~/apk_clonebox/app-debug.apk ~/apk_clonebox/InfiniteClone.apk
cp -f ~/apk_clonebox/InfiniteClone.apk /sdcard/Download/InfiniteClone.apk

command -v python3 >/dev/null 2>&1 || pkg install -y python
pkill -f "http.server" >/dev/null 2>&1 || true

echo ""
echo "🎉 مبروك! اكتمل بناء InfiniteClone بنجاح!"
echo "🌐 افتح متصفح Chrome الآن وحمّل التطبيق من هذا الرابط:"
echo "http://127.0.0.1:8080/InfiniteClone.apk"
echo ""
echo "📁 أو ادخل لمدير الملفات (Download) وثبت: InfiniteClone.apk"

python3 -m http.server 8080 -d ~/apk_clonebox
