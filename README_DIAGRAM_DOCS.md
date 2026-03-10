# 📘 Class Diagram Documentation - READ ME FIRST

**Complete documentation for the Nexcore IntelliJ Plugin's Class Diagram feature**

---

## 🎯 What You've Got

I've created **comprehensive documentation** to help you understand, use, and extend the class diagram drawing functionality. Here's what's included:

---

## 📚 Documentation Files (4 documents)

### 1. **DIAGRAM_DOCS_INDEX.md** ⭐ **START HERE**
**Your navigation hub** - Read this first to understand which document to use for your needs.

**Contents:**
- Overview of all documentation
- Quick start paths for different goals
- Common tasks with time estimates
- Key concepts explained simply
- Debugging tips
- Checklists for new developers

**🎯 Read this if:** You're new to the codebase or need to find specific information quickly.

---

### 2. **DIAGRAM_ARCHITECTURE_SUMMARY.md** 🏗️ **UNDERSTAND THE SYSTEM**
**High-level architecture and design** - How everything fits together.

**Contents:**
- Visual architecture diagrams
- Step-by-step execution flow
- Data flow from source code to rendered diagram
- Key algorithms explained
- Performance characteristics
- Troubleshooting guide with solutions

**🎯 Read this if:** You want to understand HOW the diagram system works.

---

### 3. **DIAGRAM_DRAWING_GUIDE.md** 📐 **TECHNICAL DEEP DIVE**
**Detailed technical reference** - Every method, every constant, every decision explained.

**Contents:**
- Complete API reference
- Box width/height documentation
- Threading model requirements
- Coordinate calculation formulas
- Extension patterns and templates
- Performance optimization strategies

**🎯 Read this if:** You need technical details or want to become an expert.

---

### 4. **CUSTOM_ACTIONS_GUIDE.md** 🛠️ **PRACTICAL EXAMPLES**
**Copy-paste ready code examples** - Add features in minutes.

**Contents:**
- ✅ Context menus (right-click actions)
- ✅ Hover tooltips with method signatures
- ✅ Zoom in/out controls
- ✅ Export to PNG functionality
- ✅ Custom color themes
- ✅ Filter controls for class types
- ✅ Complete working examples
- ✅ Testing checklists

**🎯 Read this if:** You want to add a specific feature RIGHT NOW.

---

### 5. **DIAGRAM_QUICK_REF.md** 📄 **CHEAT SHEET**
**One-page visual reference** - Print and keep at your desk.

**Contents:**
- Visual box dimension diagram
- Color codes and RGB values
- Coordinate formulas
- Quick code snippets
- Common errors and fixes
- Performance tips

**🎯 Read this if:** You need a quick lookup while coding.

---

## 🚀 Quick Start Guide

### Scenario 1: "I'm New - Where Do I Start?"

**Step 1:** Read `DIAGRAM_DOCS_INDEX.md` (10 min)
- Understand what documentation exists
- Learn key concepts

**Step 2:** Read `DIAGRAM_ARCHITECTURE_SUMMARY.md` (20 min)
- See the big picture
- Understand data flow

**Step 3:** Open `ClassDiagramPanel.java` and follow along with comments

**Total Time:** 30 minutes to understand the system

---

### Scenario 2: "I Need to Add a Feature Now!"

**Step 1:** Go to `CUSTOM_ACTIONS_GUIDE.md` (2 min)

**Step 2:** Find the section for your feature:
- Section 1: Context Menu
- Section 2: Tooltips
- Section 3: Zoom
- Section 4: Export PNG
- Section 5: Colors
- Section 6: Filters

**Step 3:** Copy-paste the code (10 min)

**Step 4:** Test it (5 min)

**Total Time:** 15-20 minutes to add a feature

---

### Scenario 3: "Something's Broken - Help!"

**Step 1:** Check `DIAGRAM_ARCHITECTURE_SUMMARY.md` → Troubleshooting Guide

**Step 2:** Find your error message:
- "Slow operations on EDT" → Solution provided
- "Click not working" → Debug steps provided
- "Classes not showing" → Common causes listed
- "Diagram freezing" → Fix provided

**Step 3:** Apply the fix

**Total Time:** 5-15 minutes to fix most issues

---

### Scenario 4: "I Want to Master This System"

**Day 1:** Read all 4 main documents (2 hours)

**Day 2:** Study `ClassDiagramPanel.java` source code with docs open (2 hours)

**Day 3:** Implement a custom feature from `CUSTOM_ACTIONS_GUIDE.md` (1 hour)

**Day 4:** Try adding a new component type (see extension template) (2 hours)

**Total Time:** 1 week to become proficient

---

## 📊 What Each Document Covers

```
DIAGRAM_DOCS_INDEX.md
├─ Navigation guide
├─ Learning paths
├─ Common tasks
└─ Key concepts overview

DIAGRAM_ARCHITECTURE_SUMMARY.md
├─ How it works (architecture)
├─ Data flow diagrams
├─ Key algorithms
├─ Performance guide
└─ Troubleshooting

DIAGRAM_DRAWING_GUIDE.md
├─ API reference
├─ Threading model
├─ Visual layout specs
├─ Extension patterns
└─ Optimization tips

CUSTOM_ACTIONS_GUIDE.md
├─ Context menu example
├─ Tooltip example
├─ Zoom example
├─ Export PNG example
├─ Color customization
└─ Filter controls

DIAGRAM_QUICK_REF.md
├─ Visual dimension diagram
├─ Color codes
├─ Coordinate formulas
├─ Code snippets
└─ Error fixes
```

---

## 🎨 Visual Example: What You Can Build

### Current State (What Exists Now)
```
[MainClass]    [UserService]    [UserDAO]
     │               │               │
     ▌ getUserById() │               │
     ▌───────────────→▌ findUser()   │
     ▌               ▌───────────────→▌ query()
     ▌               ▌←───────────────▌
     ▌←──────────────▌               │
     │               │               │
```

**Features:**
- ✅ Click to navigate to source
- ✅ Shows method calls as arrows
- ✅ Shows control structures (if/try/loop)
- ✅ Filters out unimportant classes

### What You Can Add (With Documentation)
```
[MainClass]    [UserService]    [UserDAO]
  (tooltip)      (tooltip)        (tooltip)
     │               │               │
     ▌ getUserById() │               │  [Zoom: 100% ▼]
     ▌───────────────→▌ findUser()   │  [Export PNG]
     ▌               ▌───────────────→▌  [Filters ▼]
     ▌ (right-click) ▌←───────────────▌
     ▌←──────────────▌               │
     │  │ Go to Code │               │
     │  │ Find Usages│               │
     │  │ Copy Sig   │               │
     └──┴────────────┘               │
```

**New Features (from CUSTOM_ACTIONS_GUIDE.md):**
- ✅ Right-click context menu
- ✅ Hover tooltips
- ✅ Zoom controls
- ✅ Export to PNG
- ✅ Filter controls
- ✅ Custom colors

---

## 🔧 Key Technical Details

### Threading Model (IMPORTANT!)

**Rule:** PSI operations MUST be in ReadAction, painting MUST use cached data only.

```java
// ✅ CORRECT: Pre-analysis in ReadAction
ApplicationManager.getApplication().runReadAction(() -> {
    PsiMethod method = call.resolveMethod();  // OK - in ReadAction
    cache.put(call, method);
});

// Later in paintComponent (EDT):
PsiMethod method = cache.get(call);  // OK - uses cache

// ❌ WRONG: PSI in paintComponent
@Override
protected void paintComponent(Graphics g) {
    PsiMethod method = call.resolveMethod();  // ERROR - slow operation on EDT!
}
```

**See:** `DIAGRAM_ARCHITECTURE_SUMMARY.md` → Threading Model

---

### Box Dimensions

```java
// All measurements in pixels
CLASS_BOX_WIDTH = 160      // Width of class name boxes
CLASS_BOX_HEIGHT = 50      // Height of class name boxes
EXECUTION_BOX_WIDTH = 18   // Width of execution bars
STEP_HEIGHT = 40           // Vertical space between method calls
HORIZONTAL_GAP = 150       // Space between class columns
```

**See:** `DIAGRAM_QUICK_REF.md` for visual diagram

---

### Color Palette

| Element | Color | Code |
|---------|-------|------|
| Class Box | Yellow | #FFFFC8 |
| Execution Box | Light Blue | #C8E6FF |
| Arrow | Purple | #8E7CC3 |
| TRY-CATCH | Yellow | #FBB004 |
| IF Statement | Green | #34A853 |
| LOOP | Blue | #4285F8 |

**See:** `DIAGRAM_QUICK_REF.md` → Color Reference

---

## 📖 Recommended Reading Order

### For Understanding (1-2 hours)
1. `DIAGRAM_DOCS_INDEX.md` (Quick scan)
2. `DIAGRAM_ARCHITECTURE_SUMMARY.md` (Read thoroughly)
3. `ClassDiagramPanel.java` (Skim with comments)

### For Implementing Features (30 min per feature)
1. `CUSTOM_ACTIONS_GUIDE.md` (Find your feature)
2. Copy code
3. Test

### For Deep Expertise (1 week)
1. All documents in order
2. Source code review
3. Implement custom features
4. Experiment with modifications

---

## 🎓 Learning Paths

### Path A: Quick Start Developer
**Goal:** Understand enough to make changes safely

**Reading:**
- [ ] DIAGRAM_DOCS_INDEX.md
- [ ] DIAGRAM_ARCHITECTURE_SUMMARY.md (skim)
- [ ] DIAGRAM_QUICK_REF.md

**Time:** 30 minutes

---

### Path B: Feature Developer
**Goal:** Add specific features quickly

**Reading:**
- [ ] DIAGRAM_DOCS_INDEX.md (for context)
- [ ] CUSTOM_ACTIONS_GUIDE.md (your feature section)
- [ ] DIAGRAM_QUICK_REF.md (for reference)

**Time:** 20 minutes + implementation time

---

### Path C: Expert Developer
**Goal:** Master the entire system

**Reading:**
- [ ] All 5 documents completely
- [ ] Source code with docs open
- [ ] Implement multiple features
- [ ] Experiment with customizations

**Time:** 1-2 weeks

---

## ✅ Checklist for New Developers

**Before Making Changes:**
- [ ] Read DIAGRAM_DOCS_INDEX.md
- [ ] Understand threading model (ReadAction vs EDT)
- [ ] Know which constants control dimensions
- [ ] Understand componentBounds click detection

**Before Adding Features:**
- [ ] Check if example exists in CUSTOM_ACTIONS_GUIDE.md
- [ ] Understand the extension pattern
- [ ] Test in sandbox IDE first

**Before Fixing Bugs:**
- [ ] Check Troubleshooting section
- [ ] Add debug logging
- [ ] Verify PSI operations are in ReadAction

---

## 🆘 Getting Help

### Self-Service (Fastest)
1. Search the 5 documentation files for keywords
2. Check Troubleshooting section in ARCHITECTURE_SUMMARY
3. Add debug logging and check console output

### Escalation
If documentation doesn't help:
1. Collect error messages
2. Note what you were trying to do
3. Include relevant code snippet
4. Ask team with all context

---

## 📦 Files Included in This Documentation Package

```
📁 C:/ABC/demo1/
├─ DIAGRAM_DOCS_INDEX.md           ⭐ Start here
├─ DIAGRAM_ARCHITECTURE_SUMMARY.md  🏗️ How it works
├─ DIAGRAM_DRAWING_GUIDE.md         📐 Technical details
├─ CUSTOM_ACTIONS_GUIDE.md          🛠️ Code examples
├─ DIAGRAM_QUICK_REF.md             📄 Cheat sheet
└─ README_DIAGRAM_DOCS.md           📘 This file

Source Code:
└─ src/main/java/com/nexcore/nexcore/ui/
   └─ ClassDiagramPanel.java        💻 Main implementation
```

---

## 🎯 Next Steps

**Right now:**
1. Read `DIAGRAM_DOCS_INDEX.md` (10 min)
2. Choose your learning path
3. Start reading!

**Good luck and happy coding!** 🚀

---

**Documentation Created:** March 2, 2026  
**Version:** 2.0  
**Author:** Development Team  
**Plugin:** Nexcore IntelliJ Plugin

