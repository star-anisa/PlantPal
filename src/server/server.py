import firebase_admin
from firebase_admin import credentials
from firebase_admin import db
from firebase_admin import auth
import time
import smtplib
import os
from email.message import EmailMessage
from dotenv import load_dotenv

load_dotenv()

SMTP_SERVER = os.getenv("SMTP_SERVER")
SMTP_PORT = int(os.getenv("SMTP_PORT", 587))
SENDER_EMAIL = os.getenv("SENDER_EMAIL")
SENDER_PASSWORD = os.getenv("SENDER_PASSWORD")

def initialize_firebase():
    private_key = os.getenv("FIREBASE_PRIVATE_KEY")
    if not private_key:
        raise ValueError("FIREBASE_PRIVATE_KEY not found in environment variables")
    
    cred = credentials.Certificate({
        "type": os.getenv("FIREBASE_TYPE", "service_account"), 
        "project_id": os.getenv("FIREBASE_PROJECT_ID"),
        "private_key_id": os.getenv("FIREBASE_PRIVATE_KEY_ID"),
        "private_key": private_key.replace('\\n', '\n'),
        "client_email": os.getenv("FIREBASE_CLIENT_EMAIL"),
        "client_id": os.getenv("FIREBASE_CLIENT_ID"),
        "auth_uri": "https://accounts.google.com/o/oauth2/auth",
        "token_uri": "https://oauth2.googleapis.com/token",
        "auth_provider_x509_cert_url": "https://www.googleapis.com/oauth2/v1/certs",
        "client_x509_cert_url": os.getenv("FIREBASE_CLIENT_X509_CERT_URL")
    })
    
    firebase_admin.initialize_app(cred, {
        'databaseURL': os.getenv("FIREBASE_DATABASE_URL")
    })
def send_email_notification(receiver_email, username, user_id):
    subject = "Username Change Notification"
    body = f"""Hello,
    
Your username has been successfully changed to: {username}

Account details:
- User ID: {user_id}
- Email: {receiver_email}

If you didn't make this change, please contact support immediately."""

    msg = EmailMessage()
    msg.set_content(body)
    msg["Subject"] = subject
    msg["From"] = SENDER_EMAIL
    msg["To"] = receiver_email

    try:
        with smtplib.SMTP(SMTP_SERVER, SMTP_PORT) as server:
            server.starttls()
            server.login(SENDER_EMAIL, SENDER_PASSWORD)
            server.send_message(msg)
        print(f"📧 Email sent to {receiver_email}")
    except Exception as e:
        print(f"❌ Failed to send email to {receiver_email}: {str(e)}")

def monitor_username_changes():
    users_ref = db.reference('users')
    
    def callback(event):
        path_parts = event.path.strip('/').split('/')
        event_data = event.data

        try:
            user_id = path_parts[0] if len(path_parts) > 0 else None
            
            # Check for direct username update
            if len(path_parts) == 2 and path_parts[1] == 'username':
                user = auth.get_user(user_id)
                print(f"🔄 Username changed for {user.email} (UID: {user_id}): {event_data}")
                send_email_notification(user.email, event_data, user_id)
                return

            # Check for user object updates containing username
            if isinstance(event_data, dict) and 'username' in event_data:
                user = auth.get_user(user_id)
                print(f"🔄 Username updated for {user.email} (UID: {user_id}): {event_data['username']}")
                send_email_notification(user.email, event_data['username'], user_id)

        except auth.UserNotFoundError:
            print(f"❌ No user found with UID: {user_id}")
        except Exception as e:
            print(f"⚠️ Error processing event: {str(e)}")

    print("🚀 Starting username change detector...")
    print("🔎 Listening for changes in Firebase...")
    print("📧 Email notifications enabled")
    print("🛑 Press Ctrl+C to stop\n")
    
    listener = users_ref.listen(callback)
    
    try:
        while True:
            time.sleep(1)
    except KeyboardInterrupt:
        print("\n🛑 Listener stopped")
        listener.close()

if __name__ == '__main__':
    initialize_firebase()
    monitor_username_changes()