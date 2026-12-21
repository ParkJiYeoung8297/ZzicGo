export default function UserAvatar({
  size = 90,
  imageUrl,
}: {
  size?: number;
  imageUrl?: string | null;
}) {
  const finalUrl = imageUrl
    ? `${imageUrl}`
    : "/profile_cheetah.png";

  return (
    <>
        <img
      src={finalUrl}
      alt="프로필"
      className="user-avatar rounded-full object-cover"
      style={{ width: size, height: size }}
    />
    
    </>

  );
}
