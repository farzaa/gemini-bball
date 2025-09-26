import SwiftUI
import AVFoundation

// MARK: - Sport Model
struct Sport: Identifiable, Hashable, CustomStringConvertible {
    let id = UUID()
    let name: String
    let icon: String
    
    var description: String { "\(icon) \(name)" }
    
    static let sports = [
        Sport(name: "Soccer", icon: "⚽"),
        Sport(name: "Basketball", icon: "🏀"),
        Sport(name: "Tennis", icon: "🎾"),
        Sport(name: "Baseball", icon: "⚾"),
        Sport(name: "Football", icon: "🏈"),
        Sport(name: "Volleyball", icon: "🏐"),
        Sport(name: "Cricket", icon: "🏏")
    ]
}

// MARK: - Skill Model
struct Skill: Identifiable, Hashable {
    let id = UUID()
    let name: String
    let value: String
    
    static func skills(for sport: String) -> [Skill] {
        switch sport {
        case "Soccer":
            return [
                Skill(name: "Dribbling", value: "Dribbling"),
                Skill(name: "Shooting", value: "Shooting"),
                Skill(name: "Passing", value: "Passing"),
                Skill(name: "Ball Control", value: "Ball Control"),
                Skill(name: "Defending", value: "Defending"),
                Skill(name: "Heading", value: "Heading"),
                Skill(name: "Goalkeeping", value: "Goalkeeping")
            ]
        case "Basketball":
            return [
                Skill(name: "Dribbling", value: "Dribbling"),
                Skill(name: "Shooting", value: "Shooting"),
                Skill(name: "Passing", value: "Passing"),
                Skill(name: "Rebounding", value: "Rebounding"),
                Skill(name: "Guarding", value: "Guarding"),
                Skill(name: "Blocking", value: "Blocking"),
                Skill(name: "Stealing", value: "Stealing")
            ]
        case "Tennis":
            return [
                Skill(name: "Serve", value: "Serve"),
                Skill(name: "Forehand", value: "Forehand"),
                Skill(name: "Backhand", value: "Backhand"),
                Skill(name: "Volley", value: "Volley"),
                Skill(name: "Half-Volley", value: "Half-Volley"),
                Skill(name: "Overhead Smash", value: "Overhead Smash"),
                Skill(name: "Slice", value: "Slice"),
                Skill(name: "Drop Shot", value: "Drop Shot"),
                Skill(name: "Lob", value: "Lob"),
                Skill(name: "Passing Shot", value: "Passing Shot")
            ]
        case "Baseball":
            return [
                Skill(name: "Pitching", value: "Pitching"),
                Skill(name: "Batting", value: "Batting"),
                Skill(name: "Catching", value: "Catching"),
                Skill(name: "Throwing", value: "Throwing"),
                Skill(name: "Bunting", value: "Bunting")
            ]
        case "Football":
            return [
                Skill(name: "Throwing", value: "Throwing"),
                Skill(name: "Catching", value: "Catching"),
                Skill(name: "Tackling", value: "Tackling"),
                Skill(name: "Blocking", value: "Blocking"),
                Skill(name: "Kicking", value: "Kicking")
            ]
        case "Volleyball":
            return [
                Skill(name: "Serving", value: "Serving"),
                Skill(name: "Spiking", value: "Spiking"),
                Skill(name: "Bumping", value: "Bumping"),
                Skill(name: "Setting", value: "Setting"),
                Skill(name: "Digging", value: "Digging"),
                Skill(name: "Blocking", value: "Blocking")
            ]
        case "Cricket":
            return [
                Skill(name: "Batting", value: "Batting"),
                Skill(name: "Bowling", value: "Bowling"),
                Skill(name: "Fielding", value: "Fielding"),
                Skill(name: "Wicketkeeping", value: "Wicketkeeping")
            ]
        default:
            return []
        }
    }
}

// MARK: - Age Model
struct AgeOption: Identifiable, Hashable {
    let id = UUID()
    let value: String
    let label: String
    
    static let ages: [AgeOption] = (1...100).map { age in
        AgeOption(value: String(age), label: String(age))
    }
}

// MARK: - Height Model
struct HeightOption: Identifiable, Hashable {
    let id = UUID()
    let value: String
    let label: String
    
    static let heights: [HeightOption] = {
        var heights: [HeightOption] = []
        for feet in 2...7 {
            for inches in 0..<12 {
                let heightValue = "\(feet)'\(String(format: "%02d", inches))\""
                let heightLabel = "\(feet)'\(String(format: "%02d", inches))\""
                heights.append(HeightOption(value: heightValue, label: heightLabel))
            }
        }
        return heights
    }()
}

// MARK: - Camera View Component
struct CameraView: UIViewControllerRepresentable {
    let selectedSport: String
    @Binding var isPresented: Bool
    
    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.delegate = context.coordinator
        
        // Check if running on simulator
        #if targetEnvironment(simulator)
        print("Running on simulator - using photo library")
        picker.sourceType = .photoLibrary // Use photo library on simulator
        #else
        print("Running on device - using camera")
        picker.sourceType = .camera // Use camera on real device
        picker.cameraDevice = .rear
        picker.cameraFlashMode = .auto
        #endif
        
        picker.mediaTypes = ["public.movie", "public.image"] // Enable both video and image
        picker.videoQuality = .typeHigh
        picker.videoMaximumDuration = 60 // 60 seconds max
        print("UIImagePickerController created with sourceType: \(picker.sourceType.rawValue)")
        return picker
    }
    
    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}
    
    func makeCoordinator() -> Coordinator {
        Coordinator(self)
    }
    
    class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        let parent: CameraView
        
        init(_ parent: CameraView) {
            self.parent = parent
        }
        
        func imagePickerController(_ picker: UIImagePickerController, didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey : Any]) {
            // Handle the captured image/video here
            if let videoURL = info[.mediaURL] as? URL {
                print("Captured video for sport: \(parent.selectedSport) at: \(videoURL)")
                // Save video to photo library
                UISaveVideoAtPathToSavedPhotosAlbum(videoURL.path, nil, nil, nil)
            } else if let image = info[.originalImage] as? UIImage {
                print("Captured image for sport: \(parent.selectedSport)")
                // Save image to photo library
                UIImageWriteToSavedPhotosAlbum(image, nil, nil, nil)
            }
            parent.isPresented = false
        }
        
        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            parent.isPresented = false
        }
    }
}

// MARK: - Custom Dropdown Component
struct CustomDropdown<T: Identifiable & Hashable>: View where T: CustomStringConvertible {
    let title: String
    let options: [T]
    @Binding var selectedValue: T?
    let placeholder: String
    let isDisabled: Bool
    let onSelection: (() -> Void)?
    
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.caption)
                .fontWeight(.medium)
                .foregroundColor(.secondary)
            
            Menu {
                ForEach(options) { option in
                    Button(action: {
                        selectedValue = option
                        onSelection?() // Trigger camera immediately
                    }) {
                        HStack {
                            Text(option.description)
                            if selectedValue?.id == option.id {
                                Spacer()
                                Image(systemName: "checkmark")
                            }
                        }
                    }
                }
            } label: {
                HStack {
                    Text(selectedValue?.description ?? placeholder)
                        .foregroundColor(selectedValue == nil ? .secondary : .primary)
                    Spacer()
                    Image(systemName: "chevron.down")
                        .foregroundColor(.secondary)
                        .font(.caption)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(Color(.systemGray6))
                .cornerRadius(8)
            }
            .disabled(isDisabled)
        }
    }
}

// MARK: - Chat Sidebar Component
struct ChatSidebar: View {
    @Binding var selectedSport: String?
    @Binding var showSidebar: Bool
    @Binding var showCamera: Bool
    
    var body: some View {
        VStack(spacing: 0) {
            // Header
            VStack(spacing: 16) {
                HStack(spacing: 8) {
                    // Logo placeholder - you can replace with actual image
                    Image(systemName: "sportscourt")
                        .font(.title2)
                        .foregroundColor(.blue)
                    
                    Text("CoachVision")
                        .font(.headline)
                        .fontWeight(.semibold)
                }
                
                VStack(spacing: 16) {
                    // Sport Selection
                    CustomDropdown(
                        title: "Sport",
                        options: Sport.sports,
                        selectedValue: Binding(
                            get: { Sport.sports.first { $0.name == selectedSport } },
                            set: { newValue in
                                selectedSport = newValue?.name
                            }
                        ),
                        placeholder: "Select a sport",
                        isDisabled: false,
                        onSelection: {
                            print("Sport selected: \(selectedSport ?? "nil")")
                            if selectedSport != nil {
                                print("Opening camera...")
                                showCamera = true
                            }
                        }
                    )
                }
            }
            .padding()
            
            Spacer()
        }
        .overlay(
            Rectangle()
                .frame(width: 1)
                .foregroundColor(Color(.separator)),
            alignment: .trailing
        )
    }
}

// MARK: - Main Content View
struct MainContentView: View {
    @Binding var selectedSport: String?
    
    var body: some View {
        VStack(spacing: 20) {
            Text("CoachVision Analysis")
                .font(.largeTitle)
                .fontWeight(.bold)
            
            VStack(alignment: .leading, spacing: 12) {
                if let sport = selectedSport {
                    HStack {
                        Text("Sport:")
                            .fontWeight(.semibold)
                        Text(sport)
                            .foregroundColor(.blue)
                    }
                } else {
                    Text("Select a sport from the sidebar to start analysis")
                        .foregroundColor(.secondary)
                        .multilineTextAlignment(.center)
                }
            }
            .padding()
            .background(Color(.systemGray6))
            .cornerRadius(12)
            
            Spacer()
        }
        .padding()
    }
}

// MARK: - Main App View
struct SportSidebarApp: View {
    @State private var selectedSport: String?
    @State private var showSidebar = true
    @State private var showCamera = false
    
    var body: some View {
        HStack(spacing: 0) {
            if showSidebar {
                ChatSidebar(
                    selectedSport: $selectedSport,
                    showSidebar: $showSidebar,
                    showCamera: $showCamera
                )
                .transition(.move(edge: .leading))
            }
            
            VStack {
                HStack {
                    Button(action: {
                        withAnimation(.easeInOut(duration: 0.3)) {
                            showSidebar.toggle()
                        }
                    }) {
                        Image(systemName: showSidebar ? "sidebar.left" : "sidebar.left")
                            .font(.title2)
                    }
                    .padding(.leading)
                    
                    Spacer()
                }
                
                MainContentView(
                    selectedSport: $selectedSport
                )
            }
        }
        .animation(.easeInOut(duration: 0.3), value: showSidebar)
        .sheet(isPresented: $showCamera) {
            CameraView(selectedSport: selectedSport ?? "Unknown", isPresented: $showCamera)
        }
    }
}

// MARK: - App Entry Point
@main
struct SportSidebarAppMain: App {
    init() {
        print("SportSidebarAppMain launched!")
    }
    var body: some Scene {
        WindowGroup {
            SportSidebarApp()
        }
    }
}

// MARK: - Preview
struct SportSidebarApp_Previews: PreviewProvider {
    static var previews: some View {
        SportSidebarApp()
    }
}

