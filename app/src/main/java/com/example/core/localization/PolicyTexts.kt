package com.example.core.localization

import com.example.core.AppLanguage
import com.example.core.PolicyType

data class PolicySection(val heading: String, val body: String)
data class PolicyDocument(val title: String, val updatedLabel: String, val sections: List<PolicySection>)

fun getPolicyDocument(type: PolicyType, language: AppLanguage): PolicyDocument {
    val hi = language == AppLanguage.HINDI
    return when (type) {
        PolicyType.PRIVACY -> if (hi) {
            PolicyDocument(
                title = "गोपनीयता नीति",
                updatedLabel = "संस्करण 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. आपके फ़ोन पर क्या सेव होता है",
                        "आपकी चुनी हुई थीम (लाइट/डार्क/सिस्टम), भाषा (हिंदी/अंग्रेज़ी), ईज़ी मोड सेटिंग, नियम स्वीकृति स्थिति, और वैकल्पिक स्क्रीन लॉक PIN का सुरक्षित हैश (मूल अंक नहीं)। ऑफ़लाइन काम करने के लिए Firestore का स्थानीय कैश उपयोग होता है। Android ऑटो बैकअप बंद है।"
                    ),
                    PolicySection(
                        "2. Firebase क्लाउड में क्या सेव होता है",
                        "Google साइन-इन के बाद आपका UID, नाम, ईमेल, सत्यापन स्थिति, पसंद, नियम स्वीकृति समय और प्लान स्थिति Firebase Cloud Firestore में सुरक्षित रूप से रखी जाती है।"
                    ),
                    PolicySection(
                        "3. इसे कौन देख सकता है",
                        "आपका खाता और आगे के सभी हिसाब-किताब के रिकॉर्ड केवल आपके सत्यापित Google खाते के लिए खुले हैं। हम आपका डेटा किसी विज्ञापन कंपनी या तीसरे पक्ष को नहीं बेचते या साझा नहीं करते।"
                    ),
                    PolicySection(
                        "4. व्यवस्थापक (एडमिन) की तकनीकी पहुँच",
                        "तकनीकी संचालन (जैसे ब्लॉक/अनब्लॉक, प्लान सक्रिय करना, रखरखाव और सुरक्षा लॉग) के लिए सत्यापित ओनर (abdullahashraf1458@gmail.com) केवल खाता मेटाडेटा और पेमेंट प्रूफ देख सकता है। आपके व्यक्तिगत वित्तीय रिकॉर्ड ओनर डैशबोर्ड में नहीं दिखाए जाते।"
                    ),
                    PolicySection(
                        "5. अनुमतियाँ और ट्रैकिंग",
                        "RozHisab में कोई विज्ञापन, कोई ट्रैकिंग और कोई AI फीचर नहीं है। हम स्टोरेज, कॉन्टैक्ट्स, SMS या लोकेशन अनुमति कभी नहीं मांगते।"
                    )
                )
            )
        } else {
            PolicyDocument(
                title = "Privacy Policy",
                updatedLabel = "Version 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. What is stored on your phone",
                        "Your chosen theme (Light/Dark/System), language (English/Hindi), Easy Mode setting, Terms acceptance state, and a salted cryptographic hash of your optional 6–12 digit screen lock PIN (never the plaintext digits). Local Firestore cache is used for offline continuity. Android Auto Backup is disabled."
                    ),
                    PolicySection(
                        "2. What is stored in Firebase Cloud",
                        "When you sign in with Google, your account UID, display name, email, email verification state, app preferences, consent timestamp, and plan status are saved securely in Firebase Cloud Firestore."
                    ),
                    PolicySection(
                        "3. Who can access your data",
                        "Your account data and all future ledger records are isolated strictly to your own verified Google account via Firestore security rules. We never sell, rent, or share data with advertisers."
                    ),
                    PolicySection(
                        "4. Administrator technical access",
                        "For technical support and plan management (active/blocked status, manual plan activation, maintenance, and security action logs), the verified app owner (abdullahashraf1458@gmail.com) can access account metadata only—never your personal financial ledger entries."
                    ),
                    PolicySection(
                        "5. Permissions, ads & tracking",
                        "RozHisab has zero ads, zero tracking SDKs, and zero AI features. It only declares Internet, Network State, Notifications, Exact Alarm, and Boot Completed—never storage, contacts, SMS, or location."
                    )
                )
            )
        }

        PolicyType.TERMS -> if (hi) {
            PolicyDocument(
                title = "सेवा की शर्तें",
                updatedLabel = "संस्करण 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. परिचय",
                        "RozHisab, Veyora Labs द्वारा बनाया गया व्यक्तिगत, घरेलू और व्यावसायिक हिसाब-किताब ऐप है। ऐप का उपयोग करने के लिए इन शर्तों को स्वीकार करना आवश्यक है।"
                    ),
                    PolicySection(
                        "2. Google खाता और सुरक्षा",
                        "आप केवल Google साइन-इन से प्रवेश कर सकते हैं। अपने Google खाते और डिवाइस स्क्रीन लॉक को सुरक्षित रखना आपकी ज़िम्मेदारी है।"
                    ),
                    PolicySection(
                        "3. प्लान और 1-दिन के टूल",
                        "ऐप में मुफ़्त सुविधाएँ हमेशा रहेंगी। वैकल्पिक पेड प्लान और '1 Day Tools' (आगे के चरण में) मैन्युअल UPI सत्यापन के बाद सक्रिय किए जाएंगे। 1-दिन के टूल स्वीकृति के बाद 24 घंटे तक मान्य होते हैं।"
                    ),
                    PolicySection(
                        "4. आपका डेटा, आपका नियंत्रण",
                        "आपके द्वारा दर्ज किए गए सभी रिकॉर्ड आपके हैं। आप कभी भी अपना खाता हटा सकते हैं या सहायता ईमेल abdullahashraf1458@gmail.com पर संपर्क कर सकते हैं।"
                    )
                )
            )
        } else {
            PolicyDocument(
                title = "Terms of Service",
                updatedLabel = "Version 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. Welcome to RozHisab",
                        "RozHisab is built by Veyora Labs to help individuals, families, and small shops manage daily records calmly. By ticking acceptance, you agree to these terms."
                    ),
                    PolicySection(
                        "2. Account & access",
                        "Access requires a valid Google account via Credential Manager. RozHisab does not store passwords. Keeping your device and optional screen lock safe is your responsibility."
                    ),
                    PolicySection(
                        "3. Free features, Plans & 1-Day Tools",
                        "Core personal and Ghar ka Khata features remain free. Optional paid plans and '1 Day Tools' (introduced in Stage 3) are activated manually only after UPI bank verification. One-day tools remain valid for 24 hours from approval."
                    ),
                    PolicySection(
                        "4. Honest service & security notice",
                        "No software is claimed to be 100% hack-proof. We follow strong safeguards including strict per-user Firestore rules, disabled auto-backup, and zero third-party tracking. For help, write to abdullahashraf1458@gmail.com."
                    )
                )
            )
        }

        PolicyType.REFUND -> if (hi) {
            PolicyDocument(
                title = "रिफंड नीति",
                updatedLabel = "संस्करण 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. मैन्युअल UPI भुगतान",
                        "सभी पेड प्लान और 1-दिन के टूल का भुगतान मैन्युअल UPI द्वारा किया जाता है। भुगतान के बाद यूज़र UTR नंबर दर्ज करता है और स्थिति 'Pending, usually checked at night' दिखती है। कोई भी भुगतान ऑटो-अप्रूव नहीं होता।"
                    ),
                    PolicySection(
                        "2. 1-दिन की वैधता",
                        "1 Day Tools की वैधता ओनर द्वारा सत्यापन और स्वीकृति के समय से ठीक 24 घंटे होती है। एक बार स्वीकृत और सक्रिय होने के बाद डिजिटल टूल पास सामान्यतः गैर-वापसी योग्य होते हैं।"
                    ),
                    PolicySection(
                        "3. डुप्लिकेट या गलत भुगतान",
                        "यदि एक ही UTR या राशि दो बार कट गई हो या भुगतान अस्वीकार हो गया हो, तो 7 दिनों के भीतर abdullahashraf1458@gmail.com पर विवरण और रसीद भेजें। सत्यापन के बाद उचित रिफंड पर विचार किया जाएगा।"
                    )
                )
            )
        } else {
            PolicyDocument(
                title = "Refund Policy",
                updatedLabel = "Version 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. Manual UPI verification",
                        "Paid plans and 1-Day Tools use manual UPI payment. After paying, you submit your UTR reference and see 'Pending, usually checked at night'. Payments are never auto-approved; duplicate UTRs are blocked."
                    ),
                    PolicySection(
                        "2. 1-Day Tool validity",
                        "1-Day Tool passes are valid for exactly 24 hours starting from owner approval. Once activated and made available, digital tool passes are generally non-refundable."
                    ),
                    PolicySection(
                        "3. Accidental or rejected payments",
                        "If a payment is accidentally duplicated or rejected during bank verification, please email abdullahashraf1458@gmail.com within 7 days with your payment details for manual review and resolution."
                    )
                )
            )
        }

        PolicyType.ACCOUNT_DELETION -> if (hi) {
            PolicyDocument(
                title = "खाता और डेटा हटाने की नीति",
                updatedLabel = "संस्करण 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. ऐप के अंदर से खाता हटाएं",
                        "प्रोफ़ाइल → 'खाता और डेटा हटाएं' में जाएं। सुरक्षा के लिए आपसे दो बार पुष्टि और ताज़ा Google साइन-इन माँगा जाएगा।"
                    ),
                    PolicySection(
                        "2. क्या हटाया जाएगा",
                        "पुष्टि होते ही आपकी Cloud Firestore प्रोफ़ाइल, इस फ़ोन पर सेव लोकल पसंद, और स्क्रीन लॉक PIN तुरंत हटा दिए जाते हैं और आपको लॉग आउट कर दिया जाता है।"
                    ),
                    PolicySection(
                        "3. 30-दिन का ट्रैश और रिकॉर्ड",
                        "आगे के चरणों में हटाए गए व्यक्तिगत हिसाब के रिकॉर्ड पहले 30 दिन की ट्रैश सूची में सुरक्षित रहते हैं ताकि गलती से हटे डेटा को वापस लाया जा सके; 30 दिन बाद वे स्वतः साफ हो जाते हैं।"
                    ),
                    PolicySection(
                        "4. ईमेल द्वारा अनुरोध",
                        "यदि आप ऐप में लॉगिन नहीं कर पा रहे हैं, तो अपने पंजीकृत Google ईमेल से abdullahashraf1458@gmail.com पर 'Delete RozHisab Account' विषय के साथ ईमेल भेजें।"
                    )
                )
            )
        } else {
            PolicyDocument(
                title = "Account & Data Deletion",
                updatedLabel = "Version 1.0 · Veyora Labs",
                sections = listOf(
                    PolicySection(
                        "1. Delete directly inside the app",
                        "Open Profile → 'Delete Account & Data'. For your safety, deletion requires double confirmation (typing DELETE) plus a fresh Google Sign-In verification."
                    ),
                    PolicySection(
                        "2. What gets removed",
                        "Once confirmed, your Cloud Firestore profile document, local session preferences, and device screen lock PIN hash are removed immediately, and your session is signed out."
                    ),
                    PolicySection(
                        "3. 30-day trash for ledger items",
                        "In upcoming stages, individual deleted ledger entries stay recoverable in a 30-day trash bin before automatic cleanup. Full account deletion immediately removes your profile access."
                    ),
                    PolicySection(
                        "4. Request via email",
                        "If you cannot access the app, email abdullahashraf1458@gmail.com from your registered Google address with the subject 'Delete RozHisab Account'."
                    )
                )
            )
        }
    }
}
